package com.lab.service;

import com.lab.dao.EquipmentDAO;
import com.lab.entity.Equipment;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 设备业务层（成员 A 负责）
 * <p>
 * 集中处理设备大厅筛选分页、设备增删改、上下架与安全删除的业务规则；
 * 业务规则不通过时抛出 IllegalStateException，由 Servlet 捕获返回提示。
 */
public class EquipmentService {

    /** 每页固定展示条数（需求规定 8 或 10 条） */
    public static final int PAGE_SIZE = 8;

    private static final Set<String> CATEGORIES =
            new HashSet<>(Arrays.asList("开发板", "仪器仪表", "影音设备", "其他"));
    private static final Set<String> STATUSES =
            new HashSet<>(Arrays.asList("NORMAL", "REPAIRING", "OFFLINE"));

    private final EquipmentDAO equipmentDAO = new EquipmentDAO();

    /**
     * 设备大厅分页查询
     *
     * @param role     当前登录角色：学生默认隐藏“已下架”设备
     * @param keyword  名称模糊搜索关键字（可为空）
     * @param category 分类筛选（可为空）
     * @param status   状态筛选（可为空）
     * @param pageNo   请求页码，越界时自动修正到有效范围
     */
    public EquipmentPage query(String role, String keyword, String category, String status, int pageNo)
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
        int totalPages = total == 0 ? 1 : (total + PAGE_SIZE - 1) / PAGE_SIZE;
        int page = Math.min(Math.max(pageNo, 1), totalPages);
        int offset = (page - 1) * PAGE_SIZE;

        List<Equipment> list = equipmentDAO.findPage(keyword, category, status, excludeOffline, offset, PAGE_SIZE);
        return new EquipmentPage(list, page, totalPages, total, PAGE_SIZE);
    }

    /**
     * 按主键查询设备（管理员编辑表单回显使用）
     */
    public Equipment findById(int id) throws SQLException {
        return equipmentDAO.findById(id);
    }

    /**
     * 新增设备：校验名称/分类/位置/数量，新增后可用库存等于总数量
     */
    public void add(String name, String category, String location, int totalQty) throws SQLException {
        name = requireText(name, "设备名称", 60);
        category = requireCategory(category);
        location = requireText(location, "存放位置", 60);
        if (totalQty < 1) {
            throw new IllegalStateException("设备总数量必须大于 0");
        }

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
    public void update(int id, String name, String category, String location, int totalQty) throws SQLException {
        Equipment old = equipmentDAO.findById(id);
        if (old == null) {
            throw new IllegalStateException("设备不存在或已被删除");
        }
        name = requireText(name, "设备名称", 60);
        category = requireCategory(category);
        location = requireText(location, "存放位置", 60);
        if (totalQty < 1) {
            throw new IllegalStateException("设备总数量必须大于 0");
        }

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
        equipmentDAO.updateStatus(id, target);
    }

    /**
     * 安全删除：存在任意历史借用或报修记录的设备禁止物理删除，提示改为下架
     */
    public void delete(int id) throws SQLException {
        if (equipmentDAO.findById(id) == null) {
            throw new IllegalStateException("设备不存在或已被删除");
        }
        if (equipmentDAO.hasAnyBorrowRecords(id) || equipmentDAO.hasAnyRepairRecords(id)) {
            throw new IllegalStateException("该设备存在历史借用或报修记录，为保留追溯数据不支持删除，请改为下架处理");
        }
        equipmentDAO.deleteById(id);
    }

    /**
     * 校验设备分类必须为系统约定的四类之一
     */
    private String requireCategory(String category) {
        String value = trimToNull(category);
        if (value == null || !CATEGORIES.contains(value)) {
            throw new IllegalStateException("请选择正确的设备分类");
        }
        return value;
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

    /**
     * 分页查询结果封装：列表 + 当前页 + 总页数 + 总条数 + 每页条数
     */
    public static class EquipmentPage {

        private final List<Equipment> list;
        private final int page;
        private final int totalPages;
        private final int total;
        private final int pageSize;

        public EquipmentPage(List<Equipment> list, int page, int totalPages, int total, int pageSize) {
            this.list = list;
            this.page = page;
            this.totalPages = totalPages;
            this.total = total;
            this.pageSize = pageSize;
        }

        public List<Equipment> getList() {
            return list;
        }

        public int getPage() {
            return page;
        }

        public int getTotalPages() {
            return totalPages;
        }

        public int getTotal() {
            return total;
        }

        public int getPageSize() {
            return pageSize;
        }
    }
}
