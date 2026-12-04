package com.lab.servlet;

import com.lab.entity.User;
import com.lab.service.UserService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.sql.SQLException;

/**
 * 用户认证控制器（成员 A 负责）
 * <p>
 * 统一入口 /user，按 action 参数分发：login / register / logout / changePwd。
 * 本类只做三件事：取参数 -> 调 Service -> 转发或重定向，不写任何 SQL。
 */
@WebServlet("/user")
public class UserServlet extends HttpServlet {

    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        handle(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        handle(req, resp);
    }

    private void handle(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        if (action == null) {
            action = "";
        }
        switch (action) {
            case "login":
                login(req, resp);
                break;
            case "register":
                register(req, resp);
                break;
            case "logout":
                logout(req, resp);
                break;
            case "changePwd":
                changePwd(req, resp);
                break;
            default:
                resp.sendRedirect(req.getContextPath() + "/login.jsp");
        }
    }

    /**
     * 登录：校验通过后将 User 写入 Session（键名 loginUser），统一跳转设备大厅
     */
    private void login(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String username = req.getParameter("username");
        try {
            User user = userService.login(username, req.getParameter("password"));
            HttpSession session = req.getSession();
            // 登录成功后更换会话 ID，防止会话固定攻击
            req.changeSessionId();
            session.setAttribute("loginUser", user);
            resp.sendRedirect(req.getContextPath() + "/equipment?action=list");
        } catch (IllegalStateException e) {
            // 回填账号并回显错误信息
            req.setAttribute("username", username);
            req.setAttribute("error", e.getMessage());
            req.getRequestDispatcher("/login.jsp").forward(req, resp);
        } catch (SQLException e) {
            req.setAttribute("error", "数据库访问异常，请确认 MySQL 服务已启动");
            req.getRequestDispatcher("/login.jsp").forward(req, resp);
        }
    }

    /**
     * 注册：成功后重定向登录页并提示，失败时回填表单
     */
    private void register(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String username = req.getParameter("username");
        String realName = req.getParameter("realName");
        try {
            userService.register(username, realName,
                    req.getParameter("password"), req.getParameter("confirmPassword"));
            String msg = URLEncoder.encode("注册成功，请使用新账号登录", "UTF-8");
            resp.sendRedirect(req.getContextPath() + "/login.jsp?msg=" + msg);
        } catch (IllegalStateException e) {
            req.setAttribute("username", username);
            req.setAttribute("realName", realName);
            req.setAttribute("error", e.getMessage());
            req.getRequestDispatcher("/register.jsp").forward(req, resp);
        } catch (SQLException e) {
            req.setAttribute("error", "数据库访问异常，请稍后重试");
            req.getRequestDispatcher("/register.jsp").forward(req, resp);
        }
    }

    /**
     * 退出登录：销毁 Session 并回到登录页
     */
    private void logout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        resp.sendRedirect(req.getContextPath() + "/login.jsp");
    }

    /**
     * 修改密码：需已登录，成功后重定向个人中心提示
     */
    private void changePwd(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loginUser = (User) req.getSession().getAttribute("loginUser");
        if (loginUser == null) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return;
        }
        try {
            userService.changePassword(loginUser.getId(),
                    req.getParameter("oldPassword"),
                    req.getParameter("newPassword"),
                    req.getParameter("confirmPassword"));
            String msg = URLEncoder.encode("密码修改成功", "UTF-8");
            resp.sendRedirect(req.getContextPath() + "/profile.jsp?msg=" + msg);
        } catch (IllegalStateException e) {
            req.setAttribute("error", e.getMessage());
            req.getRequestDispatcher("/profile.jsp").forward(req, resp);
        } catch (SQLException e) {
            req.setAttribute("error", "数据库访问异常，请稍后重试");
            req.getRequestDispatcher("/profile.jsp").forward(req, resp);
        }
    }
}
