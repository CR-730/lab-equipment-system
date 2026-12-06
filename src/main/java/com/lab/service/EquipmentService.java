package com.lab.service;

import com.lab.dao.BorrowDAO;
import com.lab.dao.EquipmentDAO;
import com.lab.dao.RepairDAO;
import com.lab.entity.Category;
import com.lab.entity.Equipment;
import com.lab.util.Page;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 设备业务层
 * <p>
 * 集中处理设备大厅筛选分页、设备增删改、上下架与安全删除的业务规则；
 * 业务规则不通过时抛出 IllegalStateException，由 Servlet 捕获返回提示。
 */
public class EquipmentService {

    /** 每页固定展示条数（需求规定 8 或 10 条） */
    public static final int PAGE_SIZE = 8;

    private static final Set<String> STATUSES =
            new HashSet<>(Arrays.asList("NORMAL", "REPAIRING", "OFFLINE"));

    private final EquipmentDAO equipmentDAO = new EquipmentDAO();
    private final BorrowDAO borrowDAO = new BorrowDAO();
    private final RepairDAO repairDAO = new RepairDAO();

    /**
     * 设备大厅分页查询
     *
     * @param role     当前登录角色：学生默认隐藏“已下架”设备
     * @param keyword  名称模糊搜索关键字（可为空）
     * @param category 分类筛选（可为空）
     * @param status   状态筛选（可为空）
     * @param pageNo   请求页码，越界时自动修正到有效范围
     */
    public Page<Equipment> query(String role, String keyword, String category, String status, int pageNo)
            throws SQLException {
        keyword = trimToNull(keyword);
        category = trimToNull(category);
        status = trimToNull(status);
        if (status != null && !STATUSES.contains(status)) {
            status = null;
        }

        // 学生端始终排除已下架设备（即使手工构造 OFFLINE 参数也覆盖为不筛选下架）
        boolean excludeOffline = "STUDENT".equals(role);
        if (excludeOffline && "OFFLINE".equals(status)) {
            status = null;
        }

        int total = equipmentDAO.count(keyword, category, status, excludeOffline);
        int totalPages = Page.pageCount(total, PAGE_SIZE);
        int page = Math.min(Math.max(pageNo, 1), totalPages);
        int offset = (page - 1) * PAGE_SIZE;

        List<Equipment> list =
                equipmentDAO.findPage(keyword, category, status, excludeOffline, offset, PAGE_SIZE);
        return new Page<>(list, total, page, PAGE_SIZE);
    }

    /**
     * 按主键查询设备（编辑表单回显、借用申请页展示使用）
     */
    public Equipment findById(int id) throws SQLException {
        return equipmentDAO.findById(id);
    }

    /**
     * 状态正常且有库存的设备（借用申请下拉列表）
     */
    public List<Equipment> findNormalWithStock() throws SQLException {
        return equipmentDAO.findNormalWithStock();
    }

    /**
     * 状态正常的设备（故障报修下拉列表）
     */
    public List<Equipment> findNormal() throws SQLException {
        return equipmentDAO.findNormal();
    }

    /**
     * 全部分类名称（筛选下拉、设备表单下拉）
     */
    public List<String> listCategories() throws SQLException {
        return equipmentDAO.findAllCategoryNames();
    }

    /**
     * 分类管理列表：分类名称 + 该分类下的设备数量
     */
    public List<Category> categoryStats() throws SQLException {
        return equipmentDAO.findCategoriesWithCount();
    }

    /**
     * 新增分类：名称非空、长度不超过 30，且不能与已有分类重名
     */
    public void addCategory(String name) throws SQLException {
        name = requireText(name, "分类名称", 30);
        if (equipmentDAO.existsCategory(name)) {
            throw new IllegalStateException("分类“" + name + "”已存在，请勿重复添加");
        }
        equipmentDAO.insertCategory(name);
    }

    /**
     * 删除分类：仍有设备使用该分类时禁止删除，避免设备分类变成无效值
     */
    public void deleteCategory(String name) throws SQLException {
        name = trimToNull(name);
        if (name == null || !equipmentDAO.existsCategory(name)) {
            throw new IllegalStateException("分类不存在或已被删除");
        }
        int used = equipmentDAO.countEquipmentsByCategory(name);
        if (used > 0) {
            throw new IllegalStateException("该分类下仍有 " + used + " 台设备，请先调整设备分类后再删除");
        }
        equipmentDAO.deleteCategory(name);
    }

    /**
     * 新增设备：校验名称/分类/位置/数量，新增后可用库存等于总数量
     */
    public void add(String name, String category, String location, int totalQty) throws SQLException {
        name = trimToNull(name);
        location = trimToNull(location);
        validate(name, category, location, totalQty);

        Equipment equipment = new Equipment();
        equipment.setName(name);
        equipment.setCategory(category);
        equipment.setLocation(location);
        equipment.setTotalQty(totalQty);
        equipment.setAvailableQty(totalQty);
        equipmentDAO.insert(equipment);
    }

    /**
     * 编辑设备：修改后的总数量不能小于当前已借出数量，并同步重算可用库存
     */
    public void update(int id, String name, String category, String location, int totalQty)
            throws SQLException {
        Equipment old = equipmentDAO.findById(id);
        if (old == null) {
            throw new IllegalStateException("设备不存在或已被删除");
        }
        name = trimToNull(name);
        location = trimToNull(location);
        validate(name, category, location, totalQty);

        int borrowed = old.getBorrowedQty();
        if (totalQty < borrowed) {
            throw new IllegalStateException("总数量不能小于当前已借出数量（已借出 " + borrowed + " 台）");
        }

        Equipment equipment = new Equipment();
        equipment.setId(id);
        equipment.setName(name);
        equipment.setCategory(category);
        equipment.setLocation(location);
        equipment.setTotalQty(totalQty);
        // 保持已借出数量不变，可用库存 = 新总数量 - 已借出数量
        equipment.setAvailableQty(totalQty - borrowed);
        equipmentDAO.update(equipment);
    }

    /**
     * 一键上下架：NORMAL <-> OFFLINE；维修中的设备必须走报修模块修复，不能直接上下架
     */
    public void toggleStatus(int id) throws SQLException {
        Equipment old = equipmentDAO.findById(id);
        if (old == null) {
            throw new IllegalStateException("设备不存在或已被删除");
        }
        if ("REPAIRING".equals(old.getStatus())) {
            throw new IllegalStateException("维修中的设备请先在报修模块标记已修复，不能直接上下架");
        }
        String target = "NORMAL".equals(old.getStatus()) ? "OFFLINE" : "NORMAL";
        equipmentDAO.updateStatus(id, old.getStatus(), target);
    }

    /**
     * 安全删除：存在任意历史借用或报修记录的设备禁止物理删除，提示改为下架
     */
    public void delete(int id) throws SQLException {
        if (equipmentDAO.findById(id) == null) {
            throw new IllegalStateException("设备不存在或已被删除");
        }
        if (borrowDAO.hasAnyBorrowRecords(id) || repairDAO.hasAnyRepairRecords(id)) {
            throw new IllegalStateException("该设备存在历史借用或报修记录，为保留追溯数据不支持删除，请改为下架处理");
        }
        equipmentDAO.deleteById(id);
    }

    /**
     * 校验设备名称、分类、存放位置与总数量
     */
    private void validate(String name, String category, String location, int totalQty) throws SQLException {
        name = requireText(name, "设备名称", 60);
        category = trimToNull(category);
        if (category == null || !equipmentDAO.existsCategory(category)) {
            throw new IllegalStateException("请选择正确的设备分类");
        }
        requireText(location, "存放位置", 60);
        if (totalQty < 1) {
            throw new IllegalStateException("设备总数量必须大于 0");
        }
    }

    /**
     * 校验必填文本：去首尾空格后不能为空，且长度不能超过数据库字段限制
     */
    private String requireText(String value, String fieldName, int maxLength) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            throw new IllegalStateException(fieldName + "不能为空");
        }
        if (trimmed.length() > maxLength) {
            throw new IllegalStateException(fieldName + "长度不能超过 " + maxLength + " 个字符");
        }
        return trimmed;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
