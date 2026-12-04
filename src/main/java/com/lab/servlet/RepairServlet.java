package com.lab.servlet;

import com.lab.service.RepairService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.sql.SQLException;
import java.util.Map;

/**
 * 设备故障报修 Servlet（成员 B 负责）
 * <p>
 * 职责：
 * 1. 报修页面与列表展示（list）：学生看自己、管理员看全部并支持状态筛选；
 * 2. 学生提交故障报修（submit）：事务写入报修单并锁定设备；
 * 3. 管理员标记已修复（fix）：事务完成报修并恢复设备正常状态。
 */
@WebServlet("/repair")
public class RepairServlet extends HttpServlet {

    private final RepairService repairService = new RepairService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, Object> loginUser = getLoginUser(req);
        if (loginUser == null) {
            // [联调替换] 合并成员 A 的 AuthFilter 与 login.jsp 后，此处改为 /login.jsp
            resp.sendRedirect(req.getContextPath() + "/mock_login.jsp");
            return;
        }

        moveFlashMessages(req);

        String role = String.valueOf(loginUser.get("role"));
        int userId = (Integer) loginUser.get("id");
        String status = req.getParameter("status");
        status = (status == null) ? "" : status.trim();

        try {
            if ("STUDENT".equals(role)) {
                // 学生端：加载正常状态设备供报修选择，并仅查询本人报修记录
                req.setAttribute("normalEquipments", repairService.findNormalEquipments());
                req.setAttribute("selectedEquipmentId", parseInt(req.getParameter("equipmentId"), 0));
                req.setAttribute("reports", repairService.listRepairs(userId, ""));
            } else {
                // 管理员端：查询全校报修记录并支持状态筛选
                req.setAttribute("reports", repairService.listRepairs(null, status));
                req.setAttribute("status", status);
            }
            req.getRequestDispatcher("/repair_list.jsp").forward(req, resp);
        } catch (SQLException e) {
            throw new ServletException("查询报修记录失败：" + e.getMessage(), e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, Object> loginUser = getLoginUser(req);
        if (loginUser == null) {
            resp.sendRedirect(req.getContextPath() + "/mock_login.jsp");
            return;
        }

        String action = req.getParameter("action");
        String role = String.valueOf(loginUser.get("role"));
        int userId = (Integer) loginUser.get("id");

        try {
            if ("submit".equals(action)) {
                if (!"STUDENT".equals(role)) {
                    setFlash(req, false, "仅学生账号可提交故障报修");
                    resp.sendRedirect(req.getContextPath() + "/repair?action=list");
                    return;
                }
                int equipmentId = parseInt(req.getParameter("equipmentId"), 0);
                String description = req.getParameter("description");
                String error = repairService.submitRepair(userId, equipmentId, description);
                setFlash(req, error == null, error == null ? "报修已提交，设备已自动锁定为“维修中”" : error);
                resp.sendRedirect(req.getContextPath() + "/repair?action=list");
            } else if ("fix".equals(action)) {
                if (!"ADMIN".equals(role)) {
                    setFlash(req, false, "无权执行管理员操作");
                    resp.sendRedirect(req.getContextPath() + "/repair?action=list");
                    return;
                }
                int id = parseInt(req.getParameter("id"), 0);
                String error = repairService.markFixed(id);
                setFlash(req, error == null, error == null ? "已标记为“已修复”，设备已恢复正常可借" : error);

                StringBuilder redirectUrl = new StringBuilder(req.getContextPath()).append("/repair?action=list");
                String status = req.getParameter("status");
                if (status != null && !status.trim().isEmpty()) {
                    redirectUrl.append("&status=").append(URLEncoder.encode(status.trim(), "UTF-8"));
                }
                resp.sendRedirect(redirectUrl.toString());
            } else {
                resp.sendRedirect(req.getContextPath() + "/repair?action=list");
            }
        } catch (SQLException e) {
            throw new ServletException("处理报修操作失败：" + e.getMessage(), e);
        }
    }

    // ==================== 内部工具方法 ====================

    // [联调替换] 合并成员 A 的 User 类后，将此处改为 (User) session.getAttribute("loginUser")
    @SuppressWarnings("unchecked")
    private Map<String, Object> getLoginUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return null;
        }
        Object obj = session.getAttribute("loginUser");
        return (obj instanceof Map) ? (Map<String, Object>) obj : null;
    }

    private void setFlash(HttpServletRequest req, boolean success, String message) {
        req.getSession().setAttribute(success ? "flashMsg" : "flashError", message);
    }

    private void moveFlashMessages(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return;
        }
        Object msg = session.getAttribute("flashMsg");
        if (msg != null) {
            req.setAttribute("msg", msg);
            session.removeAttribute("flashMsg");
        }
        Object error = session.getAttribute("flashError");
        if (error != null) {
            req.setAttribute("error", error);
            session.removeAttribute("flashError");
        }
    }

    private int parseInt(String value, int defaultValue) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
