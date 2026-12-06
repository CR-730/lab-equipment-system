package com.lab.dao;

import com.lab.entity.User;
import com.lab.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户表数据访问层（成员 A 负责）
 * <p>
 * 仅使用 PreparedStatement 防止 SQL 注入；所有方法均抛出 SQLException，由 Service 层统一处理。
 */
public class UserDAO {

    /**
     * 按登录账号（学号）查询用户
     *
     * @return 用户对象；不存在时返回 null
     */
    public User findByUsername(String username) throws SQLException {
        String sql = "SELECT id, username, password, real_name, role, created_at FROM users WHERE username = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /**
     * 按主键查询用户（个人中心、修改密码时使用）
     */
    public User findById(int id) throws SQLException {
        String sql = "SELECT id, username, password, real_name, role, created_at FROM users WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /**
     * 查询全部注册学生（管理员在个人中心“学生信息”中使用）
     * <p>
     * 只查询展示所需字段，不查询 password，避免密码进入页面与日志。
     */
    public List<User> findStudents() throws SQLException {
        String sql = "SELECT id, username, real_name, role, created_at FROM users "
                + "WHERE role = 'STUDENT' ORDER BY id ASC";
        List<User> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                User user = new User();
                user.setId(rs.getInt("id"));
                user.setUsername(rs.getString("username"));
                user.setRealName(rs.getString("real_name"));
                user.setRole(rs.getString("role"));
                user.setCreatedAt(rs.getTimestamp("created_at"));
                list.add(user);
            }
        }
        return list;
    }

    /**
     * 判断账号是否已存在（注册查重用）
     */
    public boolean existsByUsername(String username) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE username = ? LIMIT 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * 新增用户（注册），返回受影响行数
     */
    public int insert(User user) throws SQLException {
        String sql = "INSERT INTO users (username, password, real_name, role) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPassword());
            ps.setString(3, user.getRealName());
            ps.setString(4, user.getRole());
            return ps.executeUpdate();
        }
    }

    /**
     * 修改密码，返回受影响行数
     */
    public int updatePassword(int userId, String newPassword) throws SQLException {
        String sql = "UPDATE users SET password = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPassword);
            ps.setInt(2, userId);
            return ps.executeUpdate();
        }
    }

    /**
     * 写入“记住登录”令牌摘要与过期时间（同一账号同一时间只保留最近一次的令牌）
     */
    public int updateRememberToken(int userId, String tokenHash, Timestamp expiresAt) throws SQLException {
        String sql = "UPDATE users SET remember_token = ?, remember_expires = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            ps.setTimestamp(2, expiresAt);
            ps.setInt(3, userId);
            return ps.executeUpdate();
        }
    }

    /**
     * 清除“记住登录”令牌（退出登录、修改密码时调用）
     */
    public int clearRememberToken(int userId) throws SQLException {
        String sql = "UPDATE users SET remember_token = NULL, remember_expires = NULL WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate();
        }
    }

    /**
     * 根据令牌摘要查询仍未过期的用户，用于 Cookie 自动登录
     *
     * @return 用户对象；令牌无效或已过期返回 null
     */
    public User findByRememberToken(String tokenHash) throws SQLException {
        String sql = "SELECT id, username, password, real_name, role, created_at FROM users "
                + "WHERE remember_token = ? AND remember_expires > NOW()";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /**
     * 将结果集当前行封装为 User 对象
     */
    private User mapRow(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getInt("id"));
        user.setUsername(rs.getString("username"));
        user.setPassword(rs.getString("password"));
        user.setRealName(rs.getString("real_name"));
        user.setRole(rs.getString("role"));
        user.setCreatedAt(rs.getTimestamp("created_at"));
        return user;
    }
}
