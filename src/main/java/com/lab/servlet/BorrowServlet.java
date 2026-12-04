package com.lab.servlet;

import com.lab.entity.BorrowRecord;
import com.lab.service.BorrowService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 设备借用与审批看板 Servlet（成员 B 负责）
 * <p>
 * 职责：
 * 1. 学生端：借用申请页（toApply）、提交申请（apply）、我的借用分页列表（myList）、取消待审（cancel）；
 * 2. 管理员端：统计看板与审批列表（adminList）、审批通过（approve）、驳回（reject）、确认归还（returnEq）。
 */
@WebServlet("/borrow")
public class BorrowServlet extends HttpServlet {

    private static final int PAGE_SIZE = 8;
    private final BorrowService borrowService = new BorrowService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, Object> loginUser = getLoginUser(req);
        if (loginUser == null) {
            // [联调替换] 合并成员 A 的 AuthFilter 与 login.jsp 后，此处改为 /login.jsp
            resp.sendRedirect(req.getContextPath() + "/mock_login.jsp");
            return;
        }

        // 将 PRG 重定向前暂存的提示消息转入 request，适配 header.jsp
        moveFlashMessages(req);

        String action = req.getParameter("action");
        String role = String.valueOf(loginUser.get("role"));
        int userId = (Integer) loginUser.get("id");

        try {
            if ("toApply".equals(action)) {
                if (!"STUDENT".equals(role)) {
                    setFlash(req, false, "仅学生账号可发起借用申请");
                    resp.sendRedirect(req.getContextPath() + "/borrow?action=adminList");
                    return;
                }
                handleToApply(req, resp);
            } else if ("myList".equals(action)) {
                if (!"STUDENT".equals(role)) {
                    resp.sendRedirect(req.getContextPath() + "/borrow?action=adminList");
                    return;
                }
                handleList(req, resp, userId, "/my_borrows.jsp");
            } else if ("adminList".equals(action)) {
                if (!"ADMIN".equals(role)) {
                    setFlash(req, false, "无权访问管理员审批看板");
                    resp.sendRedirect(req.getContextPath() + "/borrow?action=myList");
                    return;
                }
                req.setAttribute("stats", borrowService.getDashboardStats());
                handleList(req, resp, null, "/admin_borrows.jsp");
            } else {
                // 默认按角色进入各自列表页
                String target = "ADMIN".equals(role) ? "/borrow?action=adminList" : "/borrow?action=myList";
                resp.sendRedirect(req.getContextPath() + target);
            }
        } catch (SQLException e) {
            throw new ServletException("借用业务查询失败：" + e.getMessage(), e);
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
            if ("apply".equals(action)) {
                if (!"STUDENT".equals(role)) {
                    setFlash(req, false, "仅学生账号可提交借用申请");
                    resp.sendRedirect(req.getContextPath() + "/borrow?action=adminList");
                    return;
                }
                handleApply(req, resp, userId);
            } else if ("cancel".equals(action)) {
                if (!"STUDENT".equals(role)) {
                    setFlash(req, false, "无权执行该操作");
                    resp.sendRedirect(req.getContextPath() + "/borrow?action=adminList");
                    return;
                }
                int id = parseInt(req.getParameter("id"), 0);
                String error = borrowService.cancelBorrow(id, userId);
                setFlash(req, error == null, error == null ? "已取消该借用申请" : error);
                resp.sendRedirect(buildRedirectUrl(req, "myList"));
            } else if ("approve".equals(action) || "reject".equals(action) || "returnEq".equals(action)) {
                if (!"ADMIN".equals(role)) {
                    setFlash(req, false, "无权执行管理员操作");
                    resp.sendRedirect(req.getContextPath() + "/borrow?action=myList");
                    return;
                }
                handleAdminPost(req, resp, action);
            } else {
                resp.sendRedirect(req.getContextPath() + "/index.jsp");
            }
        } catch (SQLException e) {
            throw new ServletException("借用业务处理失败：" + e.getMessage(), e);
        }
    }

    private void handleToApply(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, ServletException, IOException {
        int equipmentId = parseInt(req.getParameter("equipmentId"), 0);
        if (equipmentId > 0) {
            req.setAttribute("selectedEquipment", borrowService.findEquipmentSummary(equipmentId));
        }
        // 提供正常可借设备列表，支持直接进入页面时选择设备
        req.setAttribute("equipmentList", borrowService.findAvailableNormalEquipments());
        req.setAttribute("today", LocalDate.now().toString());
        req.getRequestDispatcher("/borrow_apply.jsp").forward(req, resp);
    }

    private void handleApply(HttpServletRequest req, HttpServletResponse resp, int userId)
            throws SQLException, IOException {
        int equipmentId = parseInt(req.getParameter("equipmentId"), 0);
        int borrowQty = parseInt(req.getParameter("borrowQty"), 0);
        Date expectedReturnDate = parseSqlDate(req.getParameter("expectedReturnDate"));
        String reason = req.getParameter("reason");

        String error = borrowService.submitBorrow(userId, equipmentId, borrowQty, expectedReturnDate, reason);
        if (error != null) {
            setFlash(req, false, error);
            String backUrl = equipmentId > 0
                    ? "/borrow?action=toApply&equipmentId=" + equipmentId
                    : "/borrow?action=toApply";
            resp.sendRedirect(req.getContextPath() + backUrl);
            return;
        }
        setFlash(req, true, "借用申请已提交，请等待管理员审批");
        resp.sendRedirect(req.getContextPath() + "/borrow?action=myList");
    }

    private void handleAdminPost(HttpServletRequest req, HttpServletResponse resp, String action)
            throws SQLException, IOException {
        int id = parseInt(req.getParameter("id"), 0);
        String error;
        String successMsg;

        if ("approve".equals(action)) {
            error = borrowService.approveBorrow(id);
            successMsg = "审批通过，已同步扣减设备可用库存";
        } else if ("reject".equals(action)) {
            error = borrowService.rejectBorrow(id, req.getParameter("rejectReason"));
            successMsg = "已驳回该借用申请";
        } else {
            error = borrowService.returnEquipment(id);
            successMsg = "已确认归还，设备可用库存已恢复";
        }

        setFlash(req, error == null, error == null ? successMsg : error);
        resp.sendRedirect(buildRedirectUrl(req, "adminList"));
    }

    private void handleList(HttpServletRequest req, HttpServletResponse resp, Integer userId, String jspPath)
            throws SQLException, ServletException, IOException {
        String status = req.getParameter("status");
        status = (status == null) ? "" : status.trim();

        int totalCount = borrowService.countRecords(userId, status);
        int totalPages = Math.max(1, (totalCount + PAGE_SIZE - 1) / PAGE_SIZE);
        int page = parseInt(req.getParameter("page"), 1);
        if (page < 1) {
            page = 1;
        } else if (page > totalPages) {
            page = totalPages;
        }

        List<BorrowRecord> records = borrowService.findPageRecords(userId, status, page, PAGE_SIZE);
        req.setAttribute("records", records);
        req.setAttribute("status", status);
        req.setAttribute("page", page);
        req.setAttribute("totalPages", totalPages);
        req.setAttribute("totalCount", totalCount);
        req.getRequestDispatcher(jspPath).forward(req, resp);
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

    private String buildRedirectUrl(HttpServletRequest req, String action) throws IOException {
        StringBuilder url = new StringBuilder(req.getContextPath()).append("/borrow?action=").append(action);
        String status = req.getParameter("status");
        if (status != null && !status.trim().isEmpty()) {
            url.append("&status=").append(URLEncoder.encode(status.trim(), "UTF-8"));
        }
        String page = req.getParameter("page");
        if (page != null && !page.trim().isEmpty()) {
            url.append("&page=").append(parseInt(page, 1));
        }
        return url.toString();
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

    private Date parseSqlDate(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Date.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
