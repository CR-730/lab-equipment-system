package com.lab.entity;

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * 用户实体类（成员 A 负责）
 * <p>
 * 对应数据表 users；登录成功后该对象会被放入 Session，键名统一为 loginUser。
 */
public class User implements Serializable {

    private Integer id;
    private String username;
    private String password;
    private String realName;
    /** 角色：STUDENT（学生）/ ADMIN（管理员） */
    private String role;
    private Timestamp createdAt;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
