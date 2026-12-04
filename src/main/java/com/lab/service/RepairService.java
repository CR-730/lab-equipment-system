package com.lab.service;

import com.lab.dao.RepairDAO;
import com.lab.entity.RepairReport;
import com.lab.util.DBUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * 设备故障报修业务 Service（成员 B 负责）
 * <p>
 * 职责：
 * 1. 封装报修单提交与维修完成处理逻辑；
 * 2. 使用 JDBC 手动事务保证报修单状态与设备状态的联动一致性（报修锁设备 / 修复恢复可借）。
 */
public class RepairService {

    private final RepairDAO repairDAO = new RepairDAO();

    /**
     * 提交故障报修（JDBC 事务：锁定设备为 REPAIRING + 插入 PENDING 报修单）
     *
     * @param reporterId  报修人 ID
     * @param equipmentId 报修设备 ID
     * @param description 故障描述
     * @return null 表示成功，否则返回错误提示
     */
    public String submitRepair(int reporterId, int equipmentId, String description) throws SQLException {
        // 1. 基础参数校验（Guard Clause 提前返回）
        if (equipmentId <= 0) {
            return "请选择故障设备";
        }
        if (description == null || description.trim().isEmpty()) {
            return "请填写故障描述";
        }
        String trimmedDesc = description.trim();
        if (trimmedDesc.length() > 255) {
            return "故障描述长度不能超过 255 个字符";
        }

        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            // 开启手动事务
            conn.setAutoCommit(false);

            // 2. 校验设备存在且处于 NORMAL 状态（维修中/已下架不可重复报修）
            String status = repairDAO.findEquipmentStatus(conn, equipmentId);
            if (status == null) {
                DBUtil.rollbackQuietly(conn);
                return "所选设备不存在";
            }
            if (!"NORMAL".equals(status)) {
                DBUtil.rollbackQuietly(conn);
                return "该设备当前处于维修中或已下架状态，无法重复报修";
            }

            // 3. 联动锁定设备为 REPAIRING（严格校验受影响行数 == 1，防止并发重复报修）
            // [联调替换] 合并成员 A 后改为调用 equipmentDAO.updateStatus(conn, equipmentId, "REPAIRING")
            int eqRows = repairDAO.updateEquipmentStatus(conn, equipmentId, "REPAIRING");
            if (eqRows != 1) {
                DBUtil.rollbackQuietly(conn);
                return "报修失败：设备状态已变更，请刷新后重试";
            }

            // 4. 插入待维修报修单（严格校验受影响行数 == 1）
            RepairReport report = new RepairReport();
            report.setEquipmentId(equipmentId);
            report.setReporterId(reporterId);
            report.setDescription(trimmedDesc);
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
     * @param repairId 报修单 ID
     * @return null 表示成功，否则返回错误提示
     */
    public String markFixed(int repairId) throws SQLException {
        if (repairId <= 0) {
            return "报修单参数无效";
        }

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

            // 2. 更新报修单状态为 FIXED 并记录修复时间（校验受影响行数 == 1）
            int repRows = repairDAO.markFixed(conn, repairId);
            if (repRows != 1) {
                DBUtil.rollbackQuietly(conn);
                return "操作失败：报修单状态已被其他操作修改";
            }

            // 3. 联动恢复设备状态为 NORMAL（校验受影响行数 == 1）
            // [联调替换] 合并成员 A 后改为调用 equipmentDAO.updateStatus(conn, report.getEquipmentId(), "NORMAL")
            int eqRows = repairDAO.updateEquipmentStatus(conn, report.getEquipmentId(), "NORMAL");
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

    public List<RepairReport> listRepairs(Integer reporterId, String status) throws SQLException {
        return repairDAO.findList(reporterId, status);
    }

    public List<Map<String, Object>> findNormalEquipments() throws SQLException {
        return repairDAO.findNormalEquipments();
    }
}
