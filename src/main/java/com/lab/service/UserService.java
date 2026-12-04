package com.lab.service;

import com.lab.dao.UserDAO;
import com.lab.entity.User;

import java.sql.SQLException;

/**
 * 用户业务层（成员 A 负责）
 * <p>
 * 集中处理注册、登录、修改密码的业务校验，业务规则不通过时抛出 IllegalStateException，
 * 由 Servlet 捕获并把提示信息返回页面。
 */
public class UserService {

    private final UserDAO userDAO = new UserDAO();

    /**
     * 登录校验：账号不存在与密码错误统一提示，避免泄露账号是否注册
     *
     * @return 校验通过的用户对象（含角色，供 Session 保存）
     */
    public User login(String username, String password) throws SQLException {
        if (isBlank(username) || isBlank(password)) {
            throw new IllegalStateException("请输入账号和密码");
        }
        User user = userDAO.findByUsername(username.trim());
        if (user == null || !user.getPassword().equals(password)) {
            throw new IllegalStateException("账号或密码错误");
        }
        return user;
    }

    /**
     * 学生注册：校验非空、长度、两次密码一致、账号唯一，默认角色 STUDENT
     */
    public void register(String username, String realName, String password, String confirmPassword)
            throws SQLException {
        username = requireText(username, "账号", 30);
        realName = requireText(realName, "姓名", 30);
        if (isBlank(password)) {
            throw new IllegalStateException("密码不能为空");
        }
        if (password.length() > 64) {
            throw new IllegalStateException("密码长度不能超过 64 个字符");
        }
        if (!password.equals(confirmPassword)) {
            throw new IllegalStateException("两次输入的密码不一致");
        }
        if (userDAO.existsByUsername(username)) {
            throw new IllegalStateException("该账号已被注册，请更换学号/账号");
        }

        User user = new User();
        user.setUsername(username);
        user.setRealName(realName);
        user.setPassword(password);
        user.setRole("STUDENT");
        userDAO.insert(user);
    }

    /**
     * 修改密码：校验原密码正确、新密码非空且两次一致
     */
    public void changePassword(int userId, String oldPassword, String newPassword, String confirmPassword)
            throws SQLException {
        if (isBlank(oldPassword)) {
            throw new IllegalStateException("请输入原密码");
        }
        if (isBlank(newPassword)) {
            throw new IllegalStateException("新密码不能为空");
        }
        if (newPassword.length() > 64) {
            throw new IllegalStateException("密码长度不能超过 64 个字符");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalStateException("两次输入的新密码不一致");
        }

        User user = userDAO.findById(userId);
        if (user == null) {
            throw new IllegalStateException("用户不存在，请重新登录");
        }
        if (!user.getPassword().equals(oldPassword)) {
            throw new IllegalStateException("原密码不正确");
        }
        userDAO.updatePassword(userId, newPassword);
    }

    /**
     * 校验必填文本：去首尾空格后不能为空，且长度不能超过数据库字段限制
     */
    private String requireText(String value, String fieldName, int maxLength) {
        if (isBlank(value)) {
            throw new IllegalStateException(fieldName + "不能为空");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalStateException(fieldName + "长度不能超过 " + maxLength + " 个字符");
        }
        return trimmed;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
