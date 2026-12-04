package com.lab.servlet;

import com.lab.util.DBUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * 【临时自测代码 - 与成员 A 联调合并前一键删除】
 * <p>
 * 职责：在成员 A 的登录页面与 UserServlet 尚未合并到主干前，
 * 为 dev-b 分支提供快速切换测试账号（管理员/学生）的模拟登录入口，
 * 往 Session 写入 loginUser（Map 结构直接兼容 header.jsp 的 EL 表达式）。
 */
@WebServlet("/mockLogin")
public class MockLoginServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        if ("logout".equals(action)) {
            if (req.getSession(false) != null) {
                req.getSession(false).invalidate();
            }
            resp.sendRedirect(req.getContextPath() + "/mock_login.jsp");
            return;
        }
        req.getRequestDispatcher("/mock_login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String userIdParam = req.getParameter("userId");
        int userId;
        try {
            userId = Integer.parseInt(userIdParam);
        } catch (NumberFormatException e) {
            resp.sendRedirect(req.getContextPath() + "/mock_login.jsp");
            return;
        }

        // 直接从 users 表读取真实测试账号，确保外键 user_id 与数据库完全一致
        String sql = "SELECT id, username, real_name, role FROM users WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, userId);
            rs = ps.executeQuery();
            if (!rs.next()) {
                req.setAttribute("error", "未找到 ID=" + userId + " 的测试账号，请确认已导入 sql/init.sql");
                req.getRequestDispatcher("/mock_login.jsp").forward(req, resp);
                return;
            }

            Map<String, Object> loginUser = new HashMap<>();
            loginUser.put("id", rs.getInt("id"));
            loginUser.put("username", rs.getString("username"));
            loginUser.put("realName", rs.getString("real_name"));
            loginUser.put("role", rs.getString("role"));

            req.getSession().setAttribute("loginUser", loginUser);

            if ("ADMIN".equals(loginUser.get("role"))) {
                resp.sendRedirect(req.getContextPath() + "/borrow?action=adminList");
            } else {
                resp.sendRedirect(req.getContextPath() + "/borrow?action=myList");
            }
        } catch (SQLException e) {
            throw new ServletException("模拟登录查询数据库失败：" + e.getMessage(), e);
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }
}
