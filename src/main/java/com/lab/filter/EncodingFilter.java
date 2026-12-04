package com.lab.filter;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 全局字符编码过滤器（公共底座）
 * <p>
 * 职责：
 * 拦截所有请求，统一将请求和响应的字符集设置为 UTF-8，
 * 防止表单提交中文参数或响应中文提示时出现乱码。
 */
@WebFilter("/*")
public class EncodingFilter implements Filter {

    private static final String CHARSET = "UTF-8";

    @Override
    public void init(FilterConfig filterConfig) {
        // 无需额外初始化配置
    }

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) servletRequest;
        HttpServletResponse resp = (HttpServletResponse) servletResponse;

        // 1. 统一设置 POST 请求体字符编码为 UTF-8
        req.setCharacterEncoding(CHARSET);

        // 2. 静态资源（CSS/JS/图片等）不覆盖 Content-Type，避免浏览器无法正确解析样式表
        String uri = req.getRequestURI();
        if (!isStaticResource(uri)) {
            resp.setCharacterEncoding(CHARSET);
            resp.setContentType("text/html;charset=" + CHARSET);
        }

        // 3. 放行给下一个过滤器或目标 Servlet/JSP
        chain.doFilter(req, resp);
    }

    /**
     * 判断当前请求是否为静态资源路径
     */
    private boolean isStaticResource(String uri) {
        return uri.contains("/static/")
                || uri.endsWith(".css")
                || uri.endsWith(".js")
                || uri.endsWith(".png")
                || uri.endsWith(".jpg")
                || uri.endsWith(".ico");
    }

    @Override
    public void destroy() {
        // 无需额外销毁操作
    }
}
