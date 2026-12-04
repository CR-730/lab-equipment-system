package com.lab.dao;

import com.lab.entity.RepairReport;
import com.lab.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 设备故障报修 DAO
 * <p>
 * 职责：
 * 1. 封装 repair_reports 表的报修单写入、状态更新与联表列表查询；
 * 2. 提供 hasAnyRepairRecords 方法，供设备模块安全删除前校验历史报修记录。
 */
public class RepairDAO {

    /**
     * 检查指定设备是否存在任意历史报修记录（供设备模块安全删除前调用）
     *
     * @param equipmentId 设备 ID
     * @return true 表示存在历史报修记录，禁止物理删除
     */
    public boolean hasAnyRepairRecords(int equipmentId) throws SQLException {
        String sql = "SELECT 1 FROM repair_reports WHERE equipment_id = ? LIMIT 1";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, equipmentId);
            rs = ps.executeQuery();
            return rs.next();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 事务内写入一条待维修报修单（初始状态 PENDING）
     *
     * @param conn   事务连接
     * @param report 报修单实体
     * @return 受影响行数
     */
    public int insert(Connection conn, RepairReport report) throws SQLException {
        String sql = "INSERT INTO repair_reports (equipment_id, reporter_id, description, status) "
                + "VALUES (?, ?, ?, 'PENDING')";
        PreparedStatement ps = null;
        try {
            ps = conn.prepareStatement(sql);
            ps.setInt(1, report.getEquipmentId());
            ps.setInt(2, report.getReporterId());
            ps.setString(3, report.getDescription());
            return ps.executeUpdate();
        } finally {
            DBUtil.close(ps, null);
        }
    }

    /**
     * 事务内按主键查询报修单
     *
     * @param conn 事务连接
     * @param id   报修单 ID
     * @return 报修单实体，不存在返回 null
     */
    public RepairReport findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT id, equipment_id, reporter_id, description, status, created_at, fixed_at "
                + "FROM repair_reports WHERE id = ?";
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            ps = conn.prepareStatement(sql);
            ps.setInt(1, id);
            rs = ps.executeQuery();
            if (!rs.next()) {
                return null;
            }
            RepairReport r = new RepairReport();
            r.setId(rs.getInt("id"));
            r.setEquipmentId(rs.getInt("equipment_id"));
            r.setReporterId(rs.getInt("reporter_id"));
            r.setDescription(rs.getString("description"));
            r.setStatus(rs.getString("status"));
            r.setCreatedAt(rs.getTimestamp("created_at"));
            r.setFixedAt(rs.getTimestamp("fixed_at"));
            return r;
        } finally {
            DBUtil.close(rs, ps, null);
        }
    }

    /**
     * 事务内标记报修单为已修复（状态从 PENDING 变为 FIXED 并写入完成时间）
     *
     * @param conn 事务连接
     * @param id   报修单 ID
     * @return 受影响行数（必须为 1 才表示更新成功）
     */
    public int markFixed(Connection conn, int id) throws SQLException {
        String sql = "UPDATE repair_reports SET status = 'FIXED', fixed_at = NOW() "
                + "WHERE id = ? AND status = 'PENDING'";
        PreparedStatement ps = null;
        try {
            ps = conn.prepareStatement(sql);
            ps.setInt(1, id);
            return ps.executeUpdate();
        } finally {
            DBUtil.close(ps, null);
        }
    }

    /**
     * 联表查询报修记录列表（reporterId 不为 null 时只查该学生，否则查全校）
     *
     * @param reporterId 报修人 ID（管理员传 null）
     * @param status     状态筛选（PENDING / FIXED，传空查全部）
     * @return 报修记录列表（待维修置顶，按报修时间倒序）
     */
    public List<RepairReport> findList(Integer reporterId, String status) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT r.id, r.equipment_id, r.reporter_id, r.description, r.status, r.created_at, r.fixed_at, "
                        + "e.name AS equipment_name, e.location AS equipment_location, "
                        + "u.username AS reporter_username, u.real_name AS reporter_name "
                        + "FROM repair_reports r "
                        + "JOIN equipments e ON r.equipment_id = e.id "
                        + "JOIN users u ON r.reporter_id = u.id "
                        + "WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (reporterId != null) {
            sql.append(" AND r.reporter_id = ?");
            params.add(reporterId);
        }
        if (status != null && !status.trim().isEmpty()) {
            sql.append(" AND r.status = ?");
            params.add(status.trim());
        }
        sql.append(" ORDER BY FIELD(r.status, 'PENDING', 'FIXED'), r.created_at DESC, r.id DESC");

        List<RepairReport> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            rs = ps.executeQuery();
            while (rs.next()) {
                RepairReport r = new RepairReport();
                r.setId(rs.getInt("id"));
                r.setEquipmentId(rs.getInt("equipment_id"));
                r.setReporterId(rs.getInt("reporter_id"));
                r.setDescription(rs.getString("description"));
                r.setStatus(rs.getString("status"));
                r.setCreatedAt(rs.getTimestamp("created_at"));
                r.setFixedAt(rs.getTimestamp("fixed_at"));
                r.setEquipmentName(rs.getString("equipment_name"));
                r.setEquipmentLocation(rs.getString("equipment_location"));
                r.setReporterUsername(rs.getString("reporter_username"));
                r.setReporterName(rs.getString("reporter_name"));
                list.add(r);
            }
            return list;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }
}
