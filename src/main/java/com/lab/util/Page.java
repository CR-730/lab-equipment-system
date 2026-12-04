package com.lab.util;

import java.util.List;

/**
 * 通用分页结果对象（设备大厅、借用列表共用）
 * <p>
 * JSP 统一通过 pageBean 取值：list（当前页数据）、page（当前页码）、
 * totalPages（总页数）、total（总条数）。
 */
public class Page<T> {

    private final List<T> list;
    private final int total;
    private final int page;
    private final int pageSize;
    private final int totalPages;

    public Page(List<T> list, int total, int page, int pageSize) {
        this.list = list;
        this.total = total;
        this.page = page;
        this.pageSize = pageSize;
        this.totalPages = pageCount(total, pageSize);
    }

    /**
     * 根据总条数与每页条数计算总页数，没有任何数据时也按 1 页计
     */
    public static int pageCount(int total, int pageSize) {
        return Math.max(1, (total + pageSize - 1) / pageSize);
    }

    public List<T> getList() {
        return list;
    }

    public int getTotal() {
        return total;
    }

    public int getPage() {
        return page;
    }

    public int getPageSize() {
        return pageSize;
    }

    public int getTotalPages() {
        return totalPages;
    }
}
