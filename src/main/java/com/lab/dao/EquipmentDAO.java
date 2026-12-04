package com.lab.dao;

import com.lab.entity.Equipment;
import com.lab.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 设备台账数据访问层（成员 A 负责）
 * <p>
 * 职责：
 * 1. 设备大厅的多条件查询与真分页（LIMIT offset, pageSize）；
 * 2. 设备台账的增删改与状态切换；
 * 3. 向成员 B 暴露两个“事务内”方法：更新可用库存、更新设备状态（由 Service 传入同一 Connection）。
 */
public class EquipmentDAO {

    /**
     * 分页统计：按名称模糊、分类、状态筛选后的总记录数。
     * excludeOffline 为 true 时排除“已下架”设备（学生端默认行为）。
     */
    public int count(String keyword, String category, String status, boolean excludeOffline) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT COUNT(*) FROM equipments" + buildWhere(keyword, category, status, excludeOffline, params);
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            fillParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /**
     * 分页查询设备列表：SQL 使用 LIMIT ? OFFSET ? 实现真分页
     *
     * @param offset 起始行下标 = (页码 - 1) * pageSize
     */
    public List<Equipment> findPage(String keyword, String category, String status, boolean excludeOffline,
                                    int offset, int pageSize) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT id, name, category, location, total_qty, available_qty, status, created_at"
                + " FROM equipments"
                + buildWhere(keyword, category, status, excludeOffline, params)
                + " ORDER BY id ASC LIMIT ? OFFSET ?";
        params.add(pageSize);
        params.add(offset);

        List<Equipment> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            fillParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    /**
     * 按主键查询设备（编辑、上下架、删除前校验使用）
     */
    public Equipment findById(int id) throws SQLException {
        String sql = "SELECT id, name, category, location, total_qty, available_qty, status, created_at"
                + " FROM equipments WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /**
     * 新增设备：新建设备默认可用库存等于总数量、状态为 NORMAL
     */
    public int insert(Equipment equipment) throws SQLException {
        String sql = "INSERT INTO equipments (name, category, location, total_qty, available_qty, status)"
                + " VALUES (?, ?, ?, ?, ?, 'NORMAL')";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, equipment.getName());
            ps.setString(2, equipment.getCategory());
            ps.setString(3, equipment.getLocation());
            ps.setInt(4, equipment.getTotalQty());
            ps.setInt(5, equipment.getAvailableQty());
            return ps.executeUpdate();
        }
    }

    /**
     * 更新设备基础信息（名称、分类、位置、总数量、可用库存），返回受影响行数
     */
    public int update(Equipment equipment) throws SQLException {
        String sql = "UPDATE equipments SET name = ?, category = ?, location = ?, total_qty = ?, available_qty = ?"
                + " WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, equipment.getName());
            ps.setString(2, equipment.getCategory());
            ps.setString(3, equipment.getLocation());
            ps.setInt(4, equipment.getTotalQty());
            ps.setInt(5, equipment.getAvailableQty());
            ps.setInt(6, equipment.getId());
            return ps.executeUpdate();
        }
    }

    /**
     * 更新设备状态（管理员上下架使用；报修模块请使用事务重载方法）
     */
    public int updateStatus(int id, String status) throws SQLException {
        String sql = "UPDATE equipments SET status = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, id);
            return ps.executeUpdate();
        }
    }

    /**
     * 物理删除设备（仅允许删除无任何历史借用/报修记录的设备，由 Service 先行校验）
     */
    public int deleteById(int id) throws SQLException {
        String sql = "DELETE FROM equipments WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }

    /**
     * 【跨表契约】事务内更新设备可用库存（供成员 B 的审批/归还/报修事务调用）
     * <p>
     * delta < 0（审批通过扣库存）：仅当设备状态为 NORMAL 且扣减后库存不小于 0 才更新；
     * delta > 0（确认归还复库存）：不限制设备状态（借出期间被报修/下架也必须能归还），
     *                         但校验恢复后库存不超过总数量。
     *
     * @return 受影响行数；返回 0 表示业务校验未通过（库存不足或设备非正常状态）
     */
    public int updateAvailableQty(Connection conn, int equipmentId, int delta) throws SQLException {
        String sql;
        if (delta < 0) {
            sql = "UPDATE equipments SET available_qty = available_qty + ?"
                    + " WHERE id = ? AND status = 'NORMAL' AND available_qty + ? >= 0";
        } else {
            sql = "UPDATE equipments SET available_qty = available_qty + ?"
                    + " WHERE id = ? AND available_qty + ? <= total_qty";
        }
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, delta);
            ps.setInt(2, equipmentId);
            ps.setInt(3, delta);
            return ps.executeUpdate();
        }
    }

    /**
     * 【跨表契约】事务内更新设备状态（供成员 B 的报修/修复事务调用）
     *
     * @param status NORMAL / REPAIRING / OFFLINE
     * @return 受影响行数
     */
    public int updateStatus(Connection conn, int equipmentId, String status) throws SQLException {
        String sql = "UPDATE equipments SET status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, equipmentId);
            return ps.executeUpdate();
        }
    }

    /**
     * 检查设备是否存在任意历史借用记录（安全删除前置校验）
     * <p>
     * TODO 联调时替换为成员 B 提供的 BorrowDAO.hasAnyBorrowRecords(equipmentId)，
     *      开发阶段直接查询 borrow_records 表，保证成员 A 可独立自测。
     */
    public boolean hasAnyBorrowRecords(int equipmentId) throws SQLException {
        String sql = "SELECT 1 FROM borrow_records WHERE equipment_id = ? LIMIT 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, equipmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * 检查设备是否存在任意历史报修记录（安全删除前置校验）
     * <p>
     * TODO 联调时替换为成员 B 提供的 RepairDAO.hasAnyRepairRecords(equipmentId)，
     *      开发阶段直接查询 repair_reports 表，保证成员 A 可独立自测。
     */
    public boolean hasAnyRepairRecords(int equipmentId) throws SQLException {
        String sql = "SELECT 1 FROM repair_reports WHERE equipment_id = ? LIMIT 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, equipmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * 拼接多条件 WHERE 子句（条件值与占位符一一对应）
     */
    private String buildWhere(String keyword, String category, String status, boolean excludeOffline,
                              List<Object> params) {
        StringBuilder sql = new StringBuilder(" WHERE 1 = 1");
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND name LIKE ?");
            params.add("%" + keyword + "%");
        }
        if (category != null && !category.isEmpty()) {
            sql.append(" AND category = ?");
            params.add(category);
        }
        if (status != null && !status.isEmpty()) {
            sql.append(" AND status = ?");
            params.add(status);
        }
        if (excludeOffline) {
            sql.append(" AND status <> 'OFFLINE'");
        }
        return sql.toString();
    }

    /**
     * 按顺序为 PreparedStatement 填充参数
     */
    private void fillParams(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    /**
     * 将结果集当前行封装为 Equipment 对象
     */
    private Equipment mapRow(ResultSet rs) throws SQLException {
        Equipment equipment = new Equipment();
        equipment.setId(rs.getInt("id"));
        equipment.setName(rs.getString("name"));
        equipment.setCategory(rs.getString("category"));
        equipment.setLocation(rs.getString("location"));
        equipment.setTotalQty(rs.getInt("total_qty"));
        equipment.setAvailableQty(rs.getInt("available_qty"));
        equipment.setStatus(rs.getString("status"));
        equipment.setCreatedAt(rs.getTimestamp("created_at"));
        return equipment;
    }
}
