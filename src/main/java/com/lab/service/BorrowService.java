package com.lab.service;

import com.lab.dao.BorrowDAO;
import com.lab.dao.EquipmentDAO;
import com.lab.entity.BorrowRecord;
import com.lab.entity.Equipment;
import com.lab.util.DBUtil;

import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 设备借用业务层
 * <p>
 * 职责：
 * 1. 封装借用申请提交、取消、审批通过/驳回、确认归还等业务规则校验；
 * 2. 使用 JDBC 手动事务控制跨表一致性（审批扣库存、归还复库存）。
 */
public class BorrowService {

    private final BorrowDAO borrowDAO = new BorrowDAO();
    private final EquipmentDAO equipmentDAO = new EquipmentDAO();

    /**
     * 学生提交借用申请（暂不扣库存，初始状态 PENDING）
     *
     * @return null 表示成功，否则返回错误提示信息
     */
    public String submitBorrow(int userId, int equipmentId, int borrowQty,
                               Date expectedReturnDate, String reason) throws SQLException {
        // 1. 基础参数校验
        if (equipmentId <= 0) {
            return "请选择需要借用的设备";
        }
        if (borrowQty <= 0) {
            return "借用数量必须为正整数";
        }
        if (expectedReturnDate == null || expectedReturnDate.toLocalDate().isBefore(LocalDate.now())) {
            return "预计归还日期不能早于今天";
        }
        String trimmedReason = reason == null ? "" : reason.trim();
        if (trimmedReason.isEmpty()) {
            return "请填写借用理由";
        }
        if (trimmedReason.length() > 255) {
            return "借用理由长度不能超过 255 个字符";
        }

        // 2. 查库核验设备实时状态与可用库存（防止绕过前端提交）
        Equipment equipment = equipmentDAO.findById(equipmentId);
        if (equipment == null) {
            return "所选设备不存在";
        }
        if (!"NORMAL".equals(equipment.getStatus())) {
            return "该设备当前处于维修中或已下架状态，暂不可借用";
        }
        if (equipment.getAvailableQty() < borrowQty) {
            return "可用库存不足，当前仅剩余 " + equipment.getAvailableQty() + " 台";
        }

        // 3. 写入待审批记录
        BorrowRecord record = new BorrowRecord();
        record.setUserId(userId);
        record.setEquipmentId(equipmentId);
        record.setBorrowQty(borrowQty);
        record.setExpectedReturnDate(expectedReturnDate);
        record.setReason(trimmedReason);
        return borrowDAO.insert(record) == 1 ? null : "提交失败，请稍后重试";
    }

    /**
     * 学生取消自己的待审批借用申请
     *
     * @return null 表示成功，否则返回错误提示
     */
    public String cancelBorrow(int recordId, int userId) throws SQLException {
        int rows = borrowDAO.cancelPendingByUser(recordId, userId);
        return rows == 1 ? null : "取消失败：记录不存在、无权操作或当前状态已不可取消";
    }

    /**
     * 管理员审批通过借用申请（JDBC 事务：扣设备库存 + 更新记录为 BORROWED）
     *
     * @return null 表示成功，否则返回错误提示
     */
    public String approveBorrow(int recordId) throws SQLException {
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            // 开启手动事务
            conn.setAutoCommit(false);

            // 1. 查询借用记录并校验状态仍为 PENDING
            BorrowRecord record = borrowDAO.findById(conn, recordId);
            if (record == null || !"PENDING".equals(record.getStatus())) {
                DBUtil.rollbackQuietly(conn);
                return "审批失败：记录不存在或当前状态不是待审批";
            }

            // 2. 扣减设备可用库存（delta < 0，内部校验 status='NORMAL' 且库存足够）
            int eqRows = equipmentDAO.updateAvailableQty(conn, record.getEquipmentId(), -record.getBorrowQty());
            if (eqRows != 1) {
                DBUtil.rollbackQuietly(conn);
                return "审批失败：设备库存不足或设备正在维修/已下架";
            }

            // 3. 更新借用记录状态为 BORROWED（校验受影响行数必须 == 1）
            int recRows = borrowDAO.approveBorrow(conn, recordId);
            if (recRows != 1) {
                DBUtil.rollbackQuietly(conn);
                return "审批失败：借用记录状态已被其他操作修改";
            }

            conn.commit();
            return null;
        } catch (SQLException e) {
            DBUtil.rollbackQuietly(conn);
            throw e;
        } finally {
            DBUtil.closeTransactionConn(conn);
        }
    }

    /**
     * 管理员驳回借用申请（不改动库存）
     *
     * @return null 表示成功，否则返回错误提示
     */
    public String rejectBorrow(int recordId, String rejectReason) throws SQLException {
        String reason = rejectReason == null ? "" : rejectReason.trim();
        if (reason.isEmpty()) {
            return "请填写驳回理由";
        }
        if (reason.length() > 255) {
            return "驳回理由长度不能超过 255 个字符";
        }
        int rows = borrowDAO.rejectBorrow(recordId, reason);
        return rows == 1 ? null : "驳回失败：记录不存在或当前状态不是待审批";
    }

    /**
     * 管理员确认设备归还（JDBC 事务：更新记录为 RETURNED + 恢复设备可用库存）
     *
     * @return null 表示成功，否则返回错误提示
     */
    public String returnEquipment(int recordId) throws SQLException {
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            // 开启手动事务
            conn.setAutoCommit(false);

            // 1. 校验借用记录状态必须为 BORROWED
            BorrowRecord record = borrowDAO.findById(conn, recordId);
            if (record == null || !"BORROWED".equals(record.getStatus())) {
                DBUtil.rollbackQuietly(conn);
                return "归还失败：记录不存在或当前状态不是借出中";
            }

            // 2. 更新借用状态为 RETURNED 并记录实际归还日期
            int recRows = borrowDAO.returnEquipment(conn, recordId);
            if (recRows != 1) {
                DBUtil.rollbackQuietly(conn);
                return "归还失败：借用记录状态已被其他操作修改";
            }

            // 3. 恢复设备可用库存（delta > 0，校验恢复后不超过设备总数量）
            int eqRows = equipmentDAO.updateAvailableQty(conn, record.getEquipmentId(), record.getBorrowQty());
            if (eqRows != 1) {
                DBUtil.rollbackQuietly(conn);
                return "归还失败：恢复库存超出设备总数量或设备不存在";
            }

            conn.commit();
            return null;
        } catch (SQLException e) {
            DBUtil.rollbackQuietly(conn);
            throw e;
        } finally {
            DBUtil.closeTransactionConn(conn);
        }
    }

    public int countRecords(Integer userId, String status) throws SQLException {
        return borrowDAO.countRecords(userId, status);
    }

    public List<BorrowRecord> findPageRecords(Integer userId, String status, int page, int pageSize)
            throws SQLException {
        int offset = (page - 1) * pageSize;
        return borrowDAO.findPageRecords(userId, status, offset, pageSize);
    }

    public Map<String, Integer> getDashboardStats() throws SQLException {
        return borrowDAO.getDashboardStats();
    }
}
