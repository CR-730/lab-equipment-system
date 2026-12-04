package com.lab.service;

import com.lab.dao.EquipmentDAO;
import com.lab.dao.RepairDAO;
import com.lab.entity.Equipment;
import com.lab.entity.RepairReport;
import com.lab.util.DBUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * 设备故障报修业务层
 * <p>
 * 职责：
 * 1. 封装报修单提交与维修完成处理逻辑；
 * 2. 使用 JDBC 手动事务保证报修单状态与设备状态的联动一致性（报修锁设备 / 修复恢复可借）。
 */
public class RepairService {

    private final RepairDAO repairDAO = new RepairDAO();
    private final EquipmentDAO equipmentDAO = new EquipmentDAO();

    /**
     * 提交故障报修（JDBC 事务：锁定设备为 REPAIRING + 插入 PENDING 报修单）
     *
     * @return null 表示成功，否则返回错误提示
     */
    public String submitRepair(int reporterId, int equipmentId, String description) throws SQLException {
        String desc = description == null ? "" : description.trim();
        if (equipmentId <= 0) {
            return "请选择故障设备";
        }
        if (desc.isEmpty()) {
            return "请填写故障描述";
        }
        if (desc.length() > 255) {
            return "故障描述长度不能超过 255 个字符";
        }

        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            // 开启手动事务
            conn.setAutoCommit(false);

            // 1. 把设备从 NORMAL 锁定为 REPAIRING：where 条件保证下架/维修中的设备不能被重复报修
            int eqRows = equipmentDAO.updateStatus(conn, equipmentId, "NORMAL", "REPAIRING");
            if (eqRows != 1) {
                DBUtil.rollbackQuietly(conn);
                return "报修失败：设备不存在、已下架或已在维修中";
            }

            // 2. 插入待维修报修单
            RepairReport report = new RepairReport();
            report.setEquipmentId(equipmentId);
            report.setReporterId(reporterId);
            report.setDescription(desc);
            int repRows = repairDAO.insert(conn, report);
            if (repRows != 1) {
                DBUtil.rollbackQuietly(conn);
                return "报修失败：保存报修记录失败";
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
     * 管理员标记报修单为已修复（JDBC 事务：更新报修单为 FIXED + 恢复设备为 NORMAL）
     *
     * @return null 表示成功，否则返回错误提示
     */
    public String markFixed(int repairId) throws SQLException {
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            // 开启手动事务
            conn.setAutoCommit(false);

            // 1. 校验报修单存在且状态为 PENDING
            RepairReport report = repairDAO.findById(conn, repairId);
            if (report == null || !"PENDING".equals(report.getStatus())) {
                DBUtil.rollbackQuietly(conn);
                return "操作失败：报修单不存在或已修复";
            }

            // 2. 更新报修单状态为 FIXED 并记录修复时间
            int repRows = repairDAO.markFixed(conn, repairId);
            if (repRows != 1) {
                DBUtil.rollbackQuietly(conn);
                return "操作失败：报修单状态已被其他操作修改";
            }

            // 3. 恢复设备状态为 NORMAL
            int eqRows = equipmentDAO.updateStatus(conn, report.getEquipmentId(), "REPAIRING", "NORMAL");
            if (eqRows != 1) {
                DBUtil.rollbackQuietly(conn);
                return "操作失败：设备状态同步恢复失败";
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
     * 报修记录列表：学生只查本人记录，管理员查全校并支持状态筛选
     */
    public List<RepairReport> listRepairs(Integer reporterId, String status) throws SQLException {
        return repairDAO.findList(reporterId, status);
    }

    /**
     * 状态正常的设备（故障报修下拉列表）
     */
    public List<Equipment> findNormalEquipments() throws SQLException {
        return equipmentDAO.findNormal();
    }
}
