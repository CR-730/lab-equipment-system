package com.lab.entity;

/**
 * 设备分类字典（管理员可自定义）
 * <p>
 * name 同时作为 equipments.category 的取值；equipmentCount 为统计查询时附带的设备数量，
 * 供分类管理页判断该分类是否仍被设备使用（使用中的分类不允许删除）。
 */
public class Category {

    private String name;
    private int equipmentCount;

    public Category() {
    }

    public Category(String name, int equipmentCount) {
        this.name = name;
        this.equipmentCount = equipmentCount;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getEquipmentCount() {
        return equipmentCount;
    }

    public void setEquipmentCount(int equipmentCount) {
        this.equipmentCount = equipmentCount;
    }
}
