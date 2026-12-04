package com.lab.entity;

import java.sql.Timestamp;

/**
 * 设备故障报修实体类（成员 B 负责）
 * <p>
 * 职责：映射 repair_reports 表字段，并附带联表查询的设备与报修人展示信息。
 */
public class RepairReport {

    private int id;
    private int equipmentId;
    private int reporterId;
    private String description;
    private String status;
    private Timestamp createdAt;
    private Timestamp fixedAt;

    // 联表展示字段（来自 equipments 与 users 表）
    private String equipmentName;
    private String equipmentLocation;
    private String reporterUsername;
    private String reporterName;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getEquipmentId() {
        return equipmentId;
    }

    public void setEquipmentId(int equipmentId) {
        this.equipmentId = equipmentId;
    }

    public int getReporterId() {
        return reporterId;
    }

    public void setReporterId(int reporterId) {
        this.reporterId = reporterId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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

    public Timestamp getFixedAt() {
        return fixedAt;
    }

    public void setFixedAt(Timestamp fixedAt) {
        this.fixedAt = fixedAt;
    }

    public String getEquipmentName() {
        return equipmentName;
    }

    public void setEquipmentName(String equipmentName) {
        this.equipmentName = equipmentName;
    }

    public String getEquipmentLocation() {
        return equipmentLocation;
    }

    public void setEquipmentLocation(String equipmentLocation) {
        this.equipmentLocation = equipmentLocation;
    }

    public String getReporterUsername() {
        return reporterUsername;
    }

    public void setReporterUsername(String reporterUsername) {
        this.reporterUsername = reporterUsername;
    }

    public String getReporterName() {
        return reporterName;
    }

    public void setReporterName(String reporterName) {
        this.reporterName = reporterName;
    }
}
