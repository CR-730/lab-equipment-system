package com.lab.filter;

import com.lab.entity.User;
import com.lab.service.UserService;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 登录态与角色权限拦截过滤器
 * <p>
 * 执行顺序约定：必须在 WEB-INF/web.xml 中排在 EncodingFilter 之后注册（不使用 @WebFilter），
 * 保证读取参数前已完成 UTF-8 编码设置。
 * <p>
 * 所有页面的访问权限都集中在本类一处配置（功能隔离）：
 * 1. 登录/注册页与公开接口直接放行；
 * 2. 未登录：尝试用“记住登录”Cookie 自动登录，失败则重定向登录页；
 * 3. 角色与 action 所需角色不符：拦截并跳回设备大厅；业务 JSP 只能由 Servlet 转发进入。
 * 学生只能看到自己的借用/报修数据（由各 Service 按登录用户 ID 查询），管理员才能审批与维护台账。
 */
public class AuthFilter implements Filter {

    /** “记住登录”Cookie 的名称（UserServlet 写入，本类读取） */
    public static final String REMEMBER_COOKIE = "rememberToken";

    /** 无需登录即可访问的页面（/home 为系统入口，自行按登录状态跳转） */
    private static final Set<String> PUBLIC_PAGES = new HashSet<>(Arrays.asList(
            "", "/", "/home", "/login.jsp", "/register.jsp", "/favicon.ico"
    ));

    /** 允许浏览器直接访问的 JSP（其余业务 JSP 只能由 Servlet 转发进入） */
    private static final Set<String> DIRECT_JSP_PAGES = new HashSet<>(Arrays.asList(
            "/login.jsp", "/register.jsp"
    ));

    /** 无需登录即可访问的 /user 接口 action */
    private static final Set<String> PUBLIC_USER_ACTIONS = new HashSet<>(Arrays.asList(
            "login", "register", "logout"
    ));

    /** 管理员专属 action：设备台账维护、分类管理、借用审批与归还、报修处理 */
    private static final Set<String> ADMIN_ACTIONS = new HashSet<>(Arrays.asList(
            "toAdd", "toEdit", "save", "toggleStatus", "delete",
            "categories", "addCategory", "deleteCategory",
            "adminList", "approve", "reject", "returnEq", "fix"
    ));

    /** 学生专属 action：发起/取消借用申请、提交故障报修 */
    private static final Set<String> STUDENT_ACTIONS = new HashSet<>(Arrays.asList(
            "toApply", "apply", "cancel", "myList", "submit"
    ));

    private final UserService userService = new UserService();

    @Override
    public void init(FilterConfig filterConfig) {
        // 无需额外初始化配置
    }

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) servletRequest;
        HttpServletResponse resp = (HttpServletResponse) servletResponse;

        String contextPath = req.getContextPath();
        String path = req.getRequestURI().substring(contextPath.length());
        String action = req.getParameter("action");

        // 1. 静态资源与公开页面/接口直接放行
        if (isStaticResource(path) || isPublic(path, action)) {
            chain.doFilter(req, resp);
            return;
        }

        // 2. 读取登录态；Session 中没有时，尝试用“记住登录”Cookie 自动登录
        HttpSession session = req.getSession(false);
        User loginUser = session == null ? null : (User) session.getAttribute("loginUser");
        if (loginUser == null) {
            loginUser = loginByRememberCookie(req);
            if (loginUser != null) {
                req.getSession(true).setAttribute("loginUser", loginUser);
            }
        }

        // 3. 仍未登录：重定向登录页，并通过 Session 传递一次性提示
        if (loginUser == null) {
            req.getSession(true).setAttribute("flashError", "请先登录后再访问该页面");
            resp.sendRedirect(contextPath + "/login.jsp");
            return;
        }

        // 4. 角色与 action 所需角色不符：拦截并跳回设备大厅
        String requiredRole = requiredRole(action);
        if (requiredRole != null && !requiredRole.equals(loginUser.getRole())) {
            req.getSession().setAttribute("flashError",
                    "ADMIN".equals(loginUser.getRole()) ? "该功能仅学生账号可用" : "无权限使用该管理功能");
            resp.sendRedirect(contextPath + "/equipment?action=list");
            return;
        }

        // 5. 业务 JSP 只能由 Servlet 转发进入，禁止浏览器直接敲地址访问
        if (path.endsWith(".jsp") && !DIRECT_JSP_PAGES.contains(path)) {
            resp.sendRedirect(contextPath + "/equipment?action=list");
            return;
        }

        // 6. 放行给目标 Servlet/JSP
        chain.doFilter(req, resp);
    }

    /**
     * 判断是否无需登录的公开路径
     */
    private boolean isPublic(String path, String action) {
        if (PUBLIC_PAGES.contains(path)) {
            return true;
        }
        return "/user".equals(path) && action != null && PUBLIC_USER_ACTIONS.contains(action);
    }

    /**
     * 返回访问该 action 所需的角色；两种角色都可访问时返回 null
     */
    private String requiredRole(String action) {
        if (action == null) {
            return null;
        }
        if (ADMIN_ACTIONS.contains(action)) {
            return "ADMIN";
        }
        return STUDENT_ACTIONS.contains(action) ? "STUDENT" : null;
    }

    /**
     * 读取“记住登录”Cookie 并自动登录；无 Cookie、令牌失效或数据库异常时返回 null
     */
    private User loginByRememberCookie(HttpServletRequest req) {
        Cookie[] cookies = req.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (REMEMBER_COOKIE.equals(cookie.getName())) {
                try {
                    return userService.loginByToken(cookie.getValue());
                } catch (SQLException e) {
                    return null;
                }
            }
        }
        return null;
    }

    /**
     * 判断是否为静态资源路径（与 EncodingFilter 保持一致）
     */
    private boolean isStaticResource(String path) {
        String lower = path.toLowerCase();
        return lower.startsWith("/static/")
                || lower.endsWith(".css")
                || lower.endsWith(".js")
                || lower.endsWith(".png")
                || lower.endsWith(".jpg")
                || lower.endsWith(".jpeg")
                || lower.endsWith(".gif")
                || lower.endsWith(".svg")
                || lower.endsWith(".ico")
                || lower.endsWith(".woff")
                || lower.endsWith(".woff2")
                || lower.endsWith(".ttf");
    }

    @Override
    public void destroy() {
        // 无需额外销毁操作
    }
}
