package com.lab.filter;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 全局字符编码过滤器（公共底座）
 * <p>
 * 职责：
 * 拦截所有请求，统一将请求和响应的字符集设置为 UTF-8，
 * 防止表单提交中文参数或响应中文提示时出现乱码。
 * <p>
 * 重要说明：
 * 本过滤器在 WEB-INF/web.xml 中显式注册并排在第一位（不使用 @WebFilter 注解），
 * 防止 Tomcat 按类名字母顺序先执行 AuthFilter 并读取参数，导致 UTF-8 编码设置失效。
 */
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

        // 2. 静态资源（CSS/JS/图片/字体等）不覆盖 Content-Type，避免浏览器无法正确解析
        //    （若后续有 Servlet 返回 JSON 或文件流，在该 Servlet 内显式重新设置 Content-Type 即可）
        String uri = req.getRequestURI();
        if (!isStaticResource(uri)) {
            resp.setCharacterEncoding(CHARSET);
            resp.setContentType("text/html;charset=" + CHARSET);
        }

        // 3. 放行给下一个过滤器或目标 Servlet/JSP
        chain.doFilter(req, resp);
    }

    /**
     * 判断当前请求是否为静态资源路径（统一转小写匹配）
     */
    private boolean isStaticResource(String uri) {
        String lower = uri.toLowerCase();
        return lower.contains("/static/")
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
