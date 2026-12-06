package com.lab.servlet;

import com.lab.entity.User;
import com.lab.filter.AuthFilter;
import com.lab.service.UserService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;

/**
 * 用户认证控制器
 * <p>
 * 统一入口 /user，按 action 参数分发：login / register / logout / profile / changePwd。
 * 本类只做三件事：取参数 -> 调 Service -> 转发或重定向，不写任何 SQL。
 */
@WebServlet({"/user", "/home"})
public class UserServlet extends BaseServlet {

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
            // 未指定 action 即为访问系统入口 /home
            home(req, resp);
            return;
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
            case "profile":
                profile(req, resp);
                break;
            default:
                resp.sendRedirect(url(req, "/login.jsp"));
        }
    }

    /**
     * 系统入口（/home，web.xml 的欢迎页）：已登录进入设备大厅，未登录进入登录页
     */
    private void home(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String target = getLoginUser(req) == null ? "/login.jsp" : "/equipment?action=list";
        resp.sendRedirect(url(req, target));
    }

    /**
     * 登录：校验通过后将 User 写入 Session（键名 loginUser），统一跳转设备大厅
     */
    private void login(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String username = param(req, "username");
        try {
            User user = userService.login(username, req.getParameter("password"));
            // 先确保会话已存在，再更换会话 ID（防止会话固定攻击），然后保存登录用户
            HttpSession session = req.getSession();
            req.changeSessionId();
            session.setAttribute("loginUser", user);

            // 勾选“记住登录”：签发令牌写入 Cookie，7 天内再次访问免输密码
            if (req.getParameter("rememberMe") != null) {
                String token = userService.createRememberToken(user.getId());
                setCookie(req, resp, AuthFilter.REMEMBER_COOKIE, token,
                        UserService.REMEMBER_DAYS * 24 * 60 * 60);
            } else {
                setCookie(req, resp, AuthFilter.REMEMBER_COOKIE, "", 0);
            }
            resp.sendRedirect(url(req, "/equipment?action=list"));
        } catch (IllegalStateException e) {
            // 回填账号并回显错误信息
            req.setAttribute("username", username);
            req.setAttribute("error", e.getMessage());
            req.getRequestDispatcher("/login.jsp").forward(req, resp);
        } catch (SQLException e) {
            req.setAttribute("username", username);
            req.setAttribute("error", "数据库访问异常，请确认 MySQL 服务已启动");
            req.getRequestDispatcher("/login.jsp").forward(req, resp);
        }
    }

    /**
     * 注册：成功后重定向登录页并提示，失败时回填表单
     */
    private void register(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String username = param(req, "username");
        String realName = param(req, "realName");
        try {
            userService.register(username, realName,
                    req.getParameter("password"), req.getParameter("confirmPassword"));
            flash(req, "注册成功，请使用新账号登录");
            resp.sendRedirect(url(req, "/login.jsp"));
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
     * 退出登录：作废“记住登录”令牌并清除 Cookie，销毁 Session 后回到登录页
     */
    private void logout(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
        User loginUser = getLoginUser(req);
        if (loginUser != null) {
            try {
                userService.clearRememberToken(loginUser.getId());
            } catch (SQLException e) {
                throw new ServletException("退出登录时清除令牌失败：" + e.getMessage(), e);
            }
        }
        setCookie(req, resp, AuthFilter.REMEMBER_COOKIE, "", 0);
        if (req.getSession(false) != null) {
            req.getSession(false).invalidate();
        }
        resp.sendRedirect(url(req, "/login.jsp"));
    }

    /**
     * 个人中心：普通学生只含“个人信息”；管理员额外加载“学生信息”（不含密码）
     */
    private void profile(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loginUser = getLoginUser(req);
        if (loginUser == null) {
            resp.sendRedirect(url(req, "/login.jsp"));
            return;
        }
        if ("ADMIN".equals(loginUser.getRole())) {
            try {
                req.setAttribute("students", userService.listStudents());
            } catch (SQLException e) {
                req.setAttribute("students", Collections.emptyList());
                req.setAttribute("error", "学生信息加载失败，请确认 MySQL 服务已启动");
            }
        }
        req.getRequestDispatcher("/profile.jsp").forward(req, resp);
    }

    /**
     * 修改密码：成功后重定向个人中心并提示
     */
    private void changePwd(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loginUser = getLoginUser(req);
        if (loginUser == null) {
            resp.sendRedirect(url(req, "/login.jsp"));
            return;
        }
        try {
            userService.changePassword(loginUser.getId(),
                    req.getParameter("oldPassword"),
                    req.getParameter("newPassword"),
                    req.getParameter("confirmPassword"));
            flash(req, "密码修改成功，下次登录请使用新密码");
            resp.sendRedirect(url(req, "/user?action=profile"));
        } catch (IllegalStateException e) {
            req.setAttribute("error", e.getMessage());
            profile(req, resp);
        } catch (SQLException e) {
            req.setAttribute("error", "数据库访问异常，请稍后重试");
            profile(req, resp);
        }
    }
}
