package com.lab.servlet;

import com.lab.entity.User;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * 所有业务 Servlet 的公共父类
 * <p>
 * 把各 Servlet 都要用到的小工具集中在这里，避免重复编写：
 * 1. 从 Session 读取当前登录用户；
 * 2. 存放“一次性提示”，重定向后由 header.jsp 取出展示；
 * 3. 解析请求参数。
 */
public abstract class BaseServlet extends HttpServlet {

    /** 一次性成功提示 / 错误提示在 Session 中的键名（与 header.jsp 约定一致） */
    public static final String FLASH_MSG = "flashMsg";
    public static final String FLASH_ERROR = "flashError";

    /**
     * 获取当前登录用户；未登录返回 null（受保护接口已由 AuthFilter 拦截，此处仅做兜底）
     */
    protected User getLoginUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (User) session.getAttribute("loginUser");
    }

    /**
     * 记录一条一次性成功提示
     */
    protected void flash(HttpServletRequest req, String message) {
        req.getSession().setAttribute(FLASH_MSG, message);
    }

    /**
     * 记录一条一次性错误提示
     */
    protected void flashError(HttpServletRequest req, String message) {
        req.getSession().setAttribute(FLASH_ERROR, message);
    }

    /**
     * 读取文本参数：去首尾空格，缺失时返回空串，便于页面回填与拼接查询条件
     */
    protected String param(HttpServletRequest req, String name) {
        String value = req.getParameter(name);
        return value == null ? "" : value.trim();
    }

    /**
     * 读取整数参数：缺失或不是数字时返回默认值
     */
    protected int intParam(HttpServletRequest req, String name, int defaultValue) {
        try {
            return Integer.parseInt(param(req, name));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * 写入 Cookie；maxAge 传 0 表示让浏览器立即删除该 Cookie
     */
    protected void setCookie(HttpServletRequest req, HttpServletResponse resp,
                             String name, String value, int maxAge) {
        Cookie cookie = new Cookie(name, value);
        cookie.setHttpOnly(true);
        cookie.setPath(req.getContextPath().isEmpty() ? "/" : req.getContextPath());
        cookie.setMaxAge(maxAge);
        resp.addCookie(cookie);
    }

    /**
     * 按当前请求的上下文路径拼出完整地址，用于重定向
     */
    protected String url(HttpServletRequest req, String path) {
        return req.getContextPath() + path;
    }
}
