package com.lab.dao;

import com.lab.entity.Category;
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
 * 3. 向借用/报修模块暴露两个“事务内”方法：更新可用库存、更新设备状态（由 Service 传入同一 Connection）。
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
     * 带前置条件地更新设备状态（管理员上下架使用）
     *
     * @param from 当前必须处于的状态，不匹配则不更新（防止并发下重复操作）
     * @param to   目标状态
     * @return 受影响行数，0 表示状态已被其他操作改变
     */
    public int updateStatus(int id, String from, String to) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            return updateStatus(conn, id, from, to);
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
     * 【跨表契约】事务内更新设备状态（供成员 B 的报修/修复事务调用，由 Service 传入同一 Connection）
     *
     * @param from 当前必须处于的状态，例如报修锁定要求 from=NORMAL，修复要求 from=REPAIRING
     * @param to   目标状态
     * @return 受影响行数，0 表示状态不满足前置条件
     */
    public int updateStatus(Connection conn, int id, String from, String to) throws SQLException {
        String sql = "UPDATE equipments SET status = ? WHERE id = ? AND status = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, to);
            ps.setInt(2, id);
            ps.setString(3, from);
            return ps.executeUpdate();
        }
    }

    /**
     * 查询状态正常且有可用库存的设备（借用申请下拉列表）
     */
    public List<Equipment> findNormalWithStock() throws SQLException {
        String sql = "SELECT id, name, category, location, total_qty, available_qty, status, created_at"
                + " FROM equipments WHERE status = 'NORMAL' AND available_qty > 0 ORDER BY id ASC";
        return queryList(sql);
    }

    /**
     * 查询状态正常的设备（故障报修下拉列表；不要求有库存，因为借出中的设备也可能需要报修）
     */
    public List<Equipment> findNormal() throws SQLException {
        String sql = "SELECT id, name, category, location, total_qty, available_qty, status, created_at"
                + " FROM equipments WHERE status = 'NORMAL' ORDER BY id ASC";
        return queryList(sql);
    }

    /**
     * 查询全部分类名称（设备表单下拉、筛选下拉与业务校验使用）
     */
    public List<String> findAllCategoryNames() throws SQLException {
        String sql = "SELECT name FROM equipment_categories ORDER BY id ASC";
        List<String> names = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                names.add(rs.getString("name"));
            }
        }
        return names;
    }

    /**
     * 分类管理页：查询分类及其设备数量（LEFT JOIN 统计，未使用的分类数量为 0）
     */
    public List<Category> findCategoriesWithCount() throws SQLException {
        String sql = "SELECT c.name, COUNT(e.id) AS equipment_count"
                + " FROM equipment_categories c"
                + " LEFT JOIN equipments e ON e.category = c.name"
                + " GROUP BY c.id, c.name ORDER BY c.id ASC";
        List<Category> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Category(rs.getString("name"), rs.getInt("equipment_count")));
            }
        }
        return list;
    }

    /**
     * 判断分类是否存在（新增设备/编辑设备时校验分类合法）
     */
    public boolean existsCategory(String name) throws SQLException {
        String sql = "SELECT 1 FROM equipment_categories WHERE name = ? LIMIT 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * 新增分类，返回受影响行数
     */
    public int insertCategory(String name) throws SQLException {
        String sql = "INSERT INTO equipment_categories (name) VALUES (?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            return ps.executeUpdate();
        }
    }

    /**
     * 删除分类（仅允许删除未被任何设备使用的分类，由 Service 先行校验）
     */
    public int deleteCategory(String name) throws SQLException {
        String sql = "DELETE FROM equipment_categories WHERE name = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            return ps.executeUpdate();
        }
    }

    /**
     * 统计某分类下的设备数量（删除分类前校验）
     */
    public int countEquipmentsByCategory(String name) throws SQLException {
        String sql = "SELECT COUNT(*) FROM equipments WHERE category = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /**
     * 执行不带参数的查询并封装为列表
     */
    private List<Equipment> queryList(String sql) throws SQLException {
        List<Equipment> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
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
