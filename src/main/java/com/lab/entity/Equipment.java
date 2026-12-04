package com.lab.entity;

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * 实验室设备实体类（成员 A 负责）
 * <p>
 * 对应数据表 equipments；available_qty 为当前可用库存，
 * 已借出数量 = total_qty - available_qty。
 */
public class Equipment implements Serializable {

    private Integer id;
    private String name;
    /** 设备分类：开发板 / 仪器仪表 / 影音设备 / 其他 */
    private String category;
    private String location;
    private Integer totalQty;
    private Integer availableQty;
    /** 状态：NORMAL（正常）/ REPAIRING（维修中）/ OFFLINE（已下架） */
    private String status;
    private Timestamp createdAt;

    /**
     * 计算当前已借出数量（总数 - 可用库存），供编辑校验与页面展示使用
     */
    public int getBorrowedQty() {
        if (totalQty == null || availableQty == null) {
            return 0;
        }
        return totalQty - availableQty;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Integer getTotalQty() {
        return totalQty;
    }

    public void setTotalQty(Integer totalQty) {
        this.totalQty = totalQty;
    }

    public Integer getAvailableQty() {
        return availableQty;
    }

    public void setAvailableQty(Integer availableQty) {
        this.availableQty = availableQty;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
