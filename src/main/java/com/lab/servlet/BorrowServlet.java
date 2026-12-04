package com.lab.servlet;

import com.lab.entity.BorrowRecord;
import com.lab.entity.User;
import com.lab.service.BorrowService;
import com.lab.service.EquipmentService;
import com.lab.util.Page;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * 设备借用控制器
 * <p>
 * 统一入口 /borrow，按 action 参数分发：
 * 学生端：toApply（申请页）、apply（提交申请）、myList（我的借用）、cancel（取消待审）；
 * 管理员端：adminList（统计看板与审批列表）、approve（通过）、reject（驳回）、returnEq（确认归还）。
 * 角色权限已由 AuthFilter 统一拦截，本类只处理业务流程。
 */
@WebServlet("/borrow")
public class BorrowServlet extends BaseServlet {

    private static final int PAGE_SIZE = 8;

    private final BorrowService borrowService = new BorrowService();
    private final EquipmentService equipmentService = new EquipmentService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        handle(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        handle(req, resp);
    }

    private void handle(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loginUser = getLoginUser(req);
        if (loginUser == null) {
            resp.sendRedirect(url(req, "/login.jsp"));
            return;
        }

        String action = req.getParameter("action");
        if (action == null) {
            // 未指定 action 时按角色进入各自的列表页
            action = "ADMIN".equals(loginUser.getRole()) ? "adminList" : "myList";
        }
        int userId = loginUser.getId();
        try {
            switch (action) {
                case "toApply":
                    toApply(req, resp);
                    break;
                case "myList":
                    list(req, resp, userId, "/my_borrows.jsp");
                    break;
                case "adminList":
                    req.setAttribute("stats", borrowService.getDashboardStats());
                    list(req, resp, null, "/admin_borrows.jsp");
                    break;
                case "apply":
                    apply(req, resp, userId);
                    break;
                case "cancel":
                    String error = borrowService.cancelBorrow(intParam(req, "id", 0), userId);
                    notifyAndRedirect(req, resp, error, "已取消该借用申请", url(req, "/borrow?action=myList"));
                    break;
                case "approve":
                case "reject":
                case "returnEq":
                    handleAdminPost(req, resp, action);
                    break;
                default:
                    resp.sendRedirect(url(req, "/equipment?action=list"));
            }
        } catch (SQLException e) {
            throw new ServletException("借用业务处理失败：" + e.getMessage(), e);
        }
    }

    /**
     * 借用申请页：从设备大厅点“申请借用”进入时带上 equipmentId，否则从下拉列表中选择设备
     */
    private void toApply(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, ServletException, IOException {
        int equipmentId = intParam(req, "equipmentId", 0);
        if (equipmentId > 0) {
            req.setAttribute("selectedEquipment", equipmentService.findById(equipmentId));
        }
        req.setAttribute("equipmentList", equipmentService.findNormalWithStock());
        req.setAttribute("today", LocalDate.now().toString());
        req.getRequestDispatcher("/borrow_apply.jsp").forward(req, resp);
    }

    /**
     * 学生提交借用申请
     */
    private void apply(HttpServletRequest req, HttpServletResponse resp, int userId)
            throws SQLException, IOException {
        int equipmentId = intParam(req, "equipmentId", 0);
        String error = borrowService.submitBorrow(userId, equipmentId,
                intParam(req, "borrowQty", 0), parseDate(req.getParameter("expectedReturnDate")),
                req.getParameter("reason"));
        if (error != null) {
            // 失败时回到申请页并带回所选设备
            flashError(req, error);
            resp.sendRedirect(url(req, equipmentId > 0
                    ? "/borrow?action=toApply&equipmentId=" + equipmentId : "/borrow?action=toApply"));
            return;
        }
        flash(req, "借用申请已提交，请等待管理员审批");
        resp.sendRedirect(url(req, "/borrow?action=myList"));
    }

    /**
     * 管理员审批通过 / 驳回 / 确认归还，完成后跳回原筛选页
     */
    private void handleAdminPost(HttpServletRequest req, HttpServletResponse resp, String action)
            throws SQLException, IOException {
        int id = intParam(req, "id", 0);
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
        notifyAndRedirect(req, resp, error, successMsg, adminListUrl(req));
    }

    /**
     * 借用列表：学生查本人记录（userId 不为 null），管理员查全校（userId 为 null）
     */
    private void list(HttpServletRequest req, HttpServletResponse resp, Integer userId, String jspPath)
            throws SQLException, ServletException, IOException {
        String status = param(req, "status");
        int total = borrowService.countRecords(userId, status);
        int totalPages = Page.pageCount(total, PAGE_SIZE);
        int page = Math.min(Math.max(intParam(req, "page", 1), 1), totalPages);

        List<BorrowRecord> records = borrowService.findPageRecords(userId, status, page, PAGE_SIZE);
        req.setAttribute("pageBean", new Page<>(records, total, page, PAGE_SIZE));
        req.setAttribute("status", status);
        req.getRequestDispatcher(jspPath).forward(req, resp);
    }

    /**
     * 审批操作后的跳转地址：保留状态筛选与页码
     */
    private String adminListUrl(HttpServletRequest req) throws IOException {
        StringBuilder target = new StringBuilder(url(req, "/borrow?action=adminList"));
        String status = param(req, "status");
        if (!status.isEmpty()) {
            target.append("&status=").append(URLEncoder.encode(status, "UTF-8"));
        }
        int page = intParam(req, "page", 1);
        if (page > 1) {
            target.append("&page=").append(page);
        }
        return target.toString();
    }

    /**
     * 按处理结果记录一条提示，并重定向到指定地址（PRG 模式，防止刷新重复提交）
     */
    private void notifyAndRedirect(HttpServletRequest req, HttpServletResponse resp,
                                  String error, String successMsg, String target) throws IOException {
        if (error == null) {
            flash(req, successMsg);
        } else {
            flashError(req, error);
        }
        resp.sendRedirect(target);
    }

    /**
     * 解析 yyyy-MM-dd 格式的日期参数，缺失或格式错误返回 null
     */
    private Date parseDate(String value) {
        try {
            return Date.valueOf(value.trim());
        } catch (IllegalArgumentException | NullPointerException e) {
            return null;
        }
    }
}
