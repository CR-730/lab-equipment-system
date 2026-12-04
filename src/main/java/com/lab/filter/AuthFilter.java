package com.lab.filter;

import com.lab.entity.User;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 登录态与角色权限拦截过滤器（成员 A 负责）
 * <p>
 * 执行顺序约定：必须在 WEB-INF/web.xml 中排在 EncodingFilter 之后注册（不使用 @WebFilter），
 * 保证读取参数前已完成 UTF-8 编码设置。
 * <p>
 * 拦截规则：
 * 1. 登录/注册页、登录注册接口、静态资源、欢迎页直接放行；
 * 2. 未登录访问受保护资源：重定向到登录页并提示；
 * 3. 学生访问管理员专属 action：拦截并跳回设备大厅提示无权限。
 */
public class AuthFilter implements Filter {

    /** 无需登录即可访问的页面 */
    private static final Set<String> PUBLIC_PAGES = new HashSet<>(Arrays.asList(
            "", "/", "/index.jsp", "/login.jsp", "/register.jsp", "/favicon.ico"
    ));

    /** 无需登录即可访问的 /user 接口 action */
    private static final Set<String> PUBLIC_USER_ACTIONS = new HashSet<>(Arrays.asList(
            "login", "register", "logout"
    ));

    /** 管理员专属 action：设备台账维护 */
    private static final Set<String> ADMIN_EQUIPMENT_ACTIONS = new HashSet<>(Arrays.asList(
            "toAdd", "toEdit", "save", "toggleStatus", "delete"
    ));

    /** 管理员专属 action：借用审批与报修处理（成员 B 的模块） */
    private static final Set<String> ADMIN_BORROW_ACTIONS = new HashSet<>(Arrays.asList(
            "adminList", "approve", "reject", "returnEq"
    ));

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

        // 2. 未登录：重定向登录页，并通过 Session 传递一次性提示
        HttpSession session = req.getSession(false);
        User loginUser = session == null ? null : (User) session.getAttribute("loginUser");
        if (loginUser == null) {
            req.getSession(true).setAttribute("flashError", "请先登录后再访问该页面");
            resp.sendRedirect(contextPath + "/login.jsp");
            return;
        }

        // 3. 已登录但学生访问管理员专属功能：拦截并跳回设备大厅
        if (!"ADMIN".equals(loginUser.getRole()) && isAdminOnly(path, action)) {
            req.getSession().setAttribute("flashError", "无权限访问该管理功能，已返回设备大厅");
            resp.sendRedirect(contextPath + "/equipment?action=list");
            return;
        }

        // 4. 放行给下一个过滤器或目标 Servlet/JSP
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
     * 判断当前请求是否属于管理员专属功能（按 Servlet 路径 + action 判定）
     */
    private boolean isAdminOnly(String path, String action) {
        if (path.startsWith("/admin/")) {
            return true;
        }
        if (action == null) {
            return false;
        }
        if ("/equipment".equals(path)) {
            return ADMIN_EQUIPMENT_ACTIONS.contains(action);
        }
        if ("/borrow".equals(path)) {
            return ADMIN_BORROW_ACTIONS.contains(action);
        }
        return "/repair".equals(path) && "fix".equals(action);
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
