package com.lab.dao;

import com.lab.entity.BorrowRecord;
import com.lab.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 设备借用记录 DAO（成员 B 负责）
 * <p>
 * 职责：
 * 1. 封装 borrow_records 表的增删改查、分页列表与管理员看板统计；
 * 2. 提供 hasAnyBorrowRecords 跨表契约方法，供成员 A 安全删除设备前校验；
 * 3. 在成员 A 的 EquipmentDAO 尚未合并前，暂代提供设备库存分流更新与摘要查询。
 */
public class BorrowDAO {

    /**
     * 【5.3 跨表契约】检查指定设备是否存在任意历史借用记录（供成员 A 安全删除前调用）
     *
     * @param equipmentId 设备 ID
     * @return true 表示存在历史借用记录，禁止物理删除
     */
    public boolean hasAnyBorrowRecords(int equipmentId) throws SQLException {
        String sql = "SELECT 1 FROM borrow_records WHERE equipment_id = ? LIMIT 1";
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
     * 新增一条待审批借用申请（此时不扣减设备库存）
     *
     * @param record 借用记录实体
     * @return 受影响行数
     */
    public int insert(BorrowRecord record) throws SQLException {
        String sql = "INSERT INTO borrow_records "
                + "(user_id, equipment_id, borrow_qty, reason, expected_return_date, status) "
                + "VALUES (?, ?, ?, ?, ?, 'PENDING')";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, record.getUserId());
            ps.setInt(2, record.getEquipmentId());
            ps.setInt(3, record.getBorrowQty());
            ps.setString(4, record.getReason());
            ps.setDate(5, record.getExpectedReturnDate());
            return ps.executeUpdate();
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /**
     * 在事务内按主键查询借用记录
     *
     * @param conn 事务连接
     * @param id   借用记录 ID
     * @return 借用记录实体，不存在则返回 null
     */
    public BorrowRecord findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT id, user_id, equipment_id, borrow_qty, reason, expected_return_date, "
                + "actual_return_date, status, reject_reason, created_at "
                + "FROM borrow_records WHERE id = ?";
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            ps = conn.prepareStatement(sql);
            ps.setInt(1, id);
            rs = ps.executeQuery();
            if (!rs.next()) {
                return null;
            }
            BorrowRecord record = new BorrowRecord();
            record.setId(rs.getInt("id"));
            record.setUserId(rs.getInt("user_id"));
            record.setEquipmentId(rs.getInt("equipment_id"));
            record.setBorrowQty(rs.getInt("borrow_qty"));
            record.setReason(rs.getString("reason"));
            record.setExpectedReturnDate(rs.getDate("expected_return_date"));
            record.setActualReturnDate(rs.getDate("actual_return_date"));
            record.setStatus(rs.getString("status"));
            record.setRejectReason(rs.getString("reject_reason"));
            record.setCreatedAt(rs.getTimestamp("created_at"));
            return record;
        } finally {
            // 事务连接由 Service 统一管理关闭，此处传 null
            DBUtil.close(rs, ps, null);
        }
    }

    /**
     * 统计借用记录总数（userId 为 null 时统计全校，否则仅统计指定学生）
     */
    public int countRecords(Integer userId, String status) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM borrow_records WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, userId, status, "");

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql.toString());
            setParams(ps, params);
            rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 分页联表查询借用记录（userId 为 null 时为管理员视图，优先置顶待审批和借出中）
     *
     * @param userId   学生 ID（传 null 查询全校）
     * @param status   状态筛选（为空则查全部）
     * @param offset   分页偏移量
     * @param pageSize 每页条数
     * @return 借用记录列表
     */
    public List<BorrowRecord> findPageRecords(Integer userId, String status, int offset, int pageSize)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT b.id, b.user_id, b.equipment_id, b.borrow_qty, b.reason, "
                        + "b.expected_return_date, b.actual_return_date, b.status, b.reject_reason, b.created_at, "
                        + "u.username, u.real_name AS user_real_name, "
                        + "e.name AS equipment_name, e.category AS equipment_category, e.location AS equipment_location, "
                        // 逾期判定：借出中超过预计日期，或已归还但实际归还日期晚于预计日期
                        + "CASE WHEN (b.status = 'BORROWED' AND b.expected_return_date < CURDATE()) "
                        + "OR (b.status = 'RETURNED' AND b.actual_return_date > b.expected_return_date) "
                        + "THEN 1 ELSE 0 END AS is_overdue "
                        + "FROM borrow_records b "
                        + "JOIN users u ON b.user_id = u.id "
                        + "JOIN equipments e ON b.equipment_id = e.id "
                        + "WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, userId, status, "b.");

        // 管理员端优先展示待审批与借出中记录，学生端按申请时间倒序
        if (userId == null) {
            sql.append(" ORDER BY FIELD(b.status, 'PENDING', 'BORROWED', 'REJECTED', 'RETURNED', 'CANCELLED'), "
                    + "b.created_at DESC, b.id DESC");
        } else {
            sql.append(" ORDER BY b.created_at DESC, b.id DESC");
        }
        sql.append(" LIMIT ?, ?");
        params.add(offset);
        params.add(pageSize);

        List<BorrowRecord> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql.toString());
            setParams(ps, params);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 学生自主取消待审批申请（仅限本人且状态为 PENDING）
     *
     * @param id     借用记录 ID
     * @param userId 当前学生 ID
     * @return 受影响行数
     */
    public int cancelPendingByUser(int id, int userId) throws SQLException {
        String sql = "UPDATE borrow_records SET status = 'CANCELLED' "
                + "WHERE id = ? AND user_id = ? AND status = 'PENDING'";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, id);
            ps.setInt(2, userId);
            return ps.executeUpdate();
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /**
     * 事务内审批通过借用申请（状态从 PENDING 变为 BORROWED）
     *
     * @param conn 事务连接
     * @param id   借用记录 ID
     * @return 受影响行数（必须为 1 才表示状态更新成功）
     */
    public int approveBorrow(Connection conn, int id) throws SQLException {
        String sql = "UPDATE borrow_records SET status = 'BORROWED' WHERE id = ? AND status = 'PENDING'";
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
     * 管理员驳回借用申请（不改动库存）
     *
     * @param id           借用记录 ID
     * @param rejectReason 驳回理由
     * @return 受影响行数
     */
    public int rejectBorrow(int id, String rejectReason) throws SQLException {
        String sql = "UPDATE borrow_records SET status = 'REJECTED', reject_reason = ? "
                + "WHERE id = ? AND status = 'PENDING'";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, rejectReason);
            ps.setInt(2, id);
            return ps.executeUpdate();
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /**
     * 事务内确认设备归还（状态从 BORROWED 变为 RETURNED，并写入实际归还日期）
     *
     * @param conn 事务连接
     * @param id   借用记录 ID
     * @return 受影响行数（必须为 1 才表示状态更新成功）
     */
    public int returnEquipment(Connection conn, int id) throws SQLException {
        String sql = "UPDATE borrow_records SET status = 'RETURNED', actual_return_date = CURDATE() "
                + "WHERE id = ? AND status = 'BORROWED'";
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
     * 管理员首页/看板 4 项实时统计指标（纯 COUNT 聚合查询）
     *
     * @return 包含 pendingCount / borrowedCount / overdueCount / repairingCount 的 Map
     */
    public Map<String, Integer> getDashboardStats() throws SQLException {
        Map<String, Integer> stats = new HashMap<>();
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            stats.put("pendingCount", countBySql(conn, "SELECT COUNT(*) FROM borrow_records WHERE status = 'PENDING'"));
            stats.put("borrowedCount", countBySql(conn, "SELECT COUNT(*) FROM borrow_records WHERE status = 'BORROWED'"));
            stats.put("overdueCount", countBySql(conn,
                    "SELECT COUNT(*) FROM borrow_records WHERE status = 'BORROWED' AND expected_return_date < CURDATE()"));
            stats.put("repairingCount", countBySql(conn, "SELECT COUNT(*) FROM equipments WHERE status = 'REPAIRING'"));
            return stats;
        } finally {
            DBUtil.close(null, conn);
        }
    }

    // ==================== 以下跨表设备方法仅用于 dev-b 独立自测 ====================
    // [联调替换] 合并成员 A 的 EquipmentDAO 后，可统一切换为调用 EquipmentDAO 对应方法

    /**
     * [联调替换] 依据 5.3 节跨表契约更新设备可用库存
     *
     * @param conn        事务连接
     * @param equipmentId 设备 ID
     * @param delta       库存变动值（审批借出传负数，确认归还传正数）
     * @return 受影响行数
     */
    public int updateEquipmentAvailableQty(Connection conn, int equipmentId, int delta) throws SQLException {
        if (delta == 0) {
            return 0;
        }
        String sql;
        if (delta < 0) {
            // 扣库存分流：校验设备处于 NORMAL 且扣减后可用库存不为负
            sql = "UPDATE equipments SET available_qty = available_qty + ? "
                    + "WHERE id = ? AND status = 'NORMAL' AND available_qty + ? >= 0";
        } else {
            // 归还复库存分流：不限制设备状态（允许已报修/下架设备归还），仅校验不超过总数量
            sql = "UPDATE equipments SET available_qty = available_qty + ? "
                    + "WHERE id = ? AND available_qty + ? <= total_qty";
        }
        PreparedStatement ps = null;
        try {
            ps = conn.prepareStatement(sql);
            ps.setInt(1, delta);
            ps.setInt(2, equipmentId);
            ps.setInt(3, delta);
            return ps.executeUpdate();
        } finally {
            DBUtil.close(ps, null);
        }
    }

    /**
     * [联调替换] 查询单个设备摘要信息（用于借用申请页展示与后端状态/库存校验）
     */
    public Map<String, Object> findEquipmentSummary(int equipmentId) throws SQLException {
        String sql = "SELECT id, name, category, location, total_qty, available_qty, status "
                + "FROM equipments WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, equipmentId);
            rs = ps.executeQuery();
            if (!rs.next()) {
                return null;
            }
            Map<String, Object> eq = new HashMap<>();
            eq.put("id", rs.getInt("id"));
            eq.put("name", rs.getString("name"));
            eq.put("category", rs.getString("category"));
            eq.put("location", rs.getString("location"));
            eq.put("totalQty", rs.getInt("total_qty"));
            eq.put("availableQty", rs.getInt("available_qty"));
            eq.put("status", rs.getString("status"));
            return eq;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * [联调替换] 查询所有状态为 NORMAL 且可用库存大于 0 的设备列表（供申请页下拉选择）
     */
    public List<Map<String, Object>> findAvailableNormalEquipments() throws SQLException {
        String sql = "SELECT id, name, category, location, available_qty "
                + "FROM equipments WHERE status = 'NORMAL' AND available_qty > 0 ORDER BY id ASC";
        List<Map<String, Object>> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                Map<String, Object> eq = new HashMap<>();
                eq.put("id", rs.getInt("id"));
                eq.put("name", rs.getString("name"));
                eq.put("category", rs.getString("category"));
                eq.put("location", rs.getString("location"));
                eq.put("availableQty", rs.getInt("available_qty"));
                list.add(eq);
            }
            return list;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    // ==================== 内部复用辅助方法 ====================

    private void appendFilters(StringBuilder sql, List<Object> params, Integer userId, String status, String alias) {
        if (userId != null) {
            sql.append(" AND ").append(alias).append("user_id = ?");
            params.add(userId);
        }
        if (status != null && !status.trim().isEmpty()) {
            sql.append(" AND ").append(alias).append("status = ?");
            params.add(status.trim());
        }
    }

    private void setParams(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private int countBySql(Connection conn, String sql) throws SQLException {
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } finally {
            DBUtil.close(rs, ps, null);
        }
    }

    private BorrowRecord mapRow(ResultSet rs) throws SQLException {
        BorrowRecord r = new BorrowRecord();
        r.setId(rs.getInt("id"));
        r.setUserId(rs.getInt("user_id"));
        r.setEquipmentId(rs.getInt("equipment_id"));
        r.setBorrowQty(rs.getInt("borrow_qty"));
        r.setReason(rs.getString("reason"));
        r.setExpectedReturnDate(rs.getDate("expected_return_date"));
        r.setActualReturnDate(rs.getDate("actual_return_date"));
        r.setStatus(rs.getString("status"));
        r.setRejectReason(rs.getString("reject_reason"));
        r.setCreatedAt(rs.getTimestamp("created_at"));
        r.setUsername(rs.getString("username"));
        r.setUserRealName(rs.getString("user_real_name"));
        r.setEquipmentName(rs.getString("equipment_name"));
        r.setEquipmentCategory(rs.getString("equipment_category"));
        r.setEquipmentLocation(rs.getString("equipment_location"));
        r.setOverdue(rs.getInt("is_overdue") == 1);
        return r;
    }
}
