package com.lab.servlet;

import com.lab.entity.User;
import com.lab.service.RepairService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.sql.SQLException;

/**
 * 设备故障报修控制器
 * <p>
 * 统一入口 /repair，按 action 参数分发：
 * list（报修页面与列表：学生看本人，管理员看全校并支持状态筛选）；
 * submit（学生提交报修）；fix（管理员标记已修复）。
 * 角色权限已由 AuthFilter 统一拦截，本类只处理业务流程。
 */
@WebServlet("/repair")
public class RepairServlet extends BaseServlet {

    private final RepairService repairService = new RepairService();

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

        boolean isAdmin = "ADMIN".equals(loginUser.getRole());
        String action = req.getParameter("action");
        if (action == null) {
            action = "list";
        }
        try {
            switch (action) {
                case "list":
                    list(req, resp, isAdmin, loginUser.getId());
                    break;
                case "submit":
                    String error = repairService.submitRepair(loginUser.getId(),
                            intParam(req, "equipmentId", 0), req.getParameter("description"));
                    if (error == null) {
                        flash(req, "报修已提交，设备已自动锁定为“维修中”");
                    } else {
                        flashError(req, error);
                    }
                    resp.sendRedirect(url(req, "/repair?action=list"));
                    break;
                case "fix":
                    String fixError = repairService.markFixed(intParam(req, "id", 0));
                    if (fixError == null) {
                        flash(req, "已标记为“已修复”，设备已恢复正常可借");
                    } else {
                        flashError(req, fixError);
                    }
                    resp.sendRedirect(listUrl(req, param(req, "status")));
                    break;
                default:
                    resp.sendRedirect(url(req, "/equipment?action=list"));
            }
        } catch (SQLException e) {
            throw new ServletException("报修业务处理失败：" + e.getMessage(), e);
        }
    }

    /**
     * 报修页面：学生端加载可选设备并只查本人记录；管理员端查全校记录并支持状态筛选
     */
    private void list(HttpServletRequest req, HttpServletResponse resp, boolean isAdmin, int userId)
            throws SQLException, ServletException, IOException {
        String status = isAdmin ? param(req, "status") : "";
        if (isAdmin) {
            req.setAttribute("status", status);
            req.setAttribute("reports", repairService.listRepairs(null, status));
        } else {
            req.setAttribute("normalEquipments", repairService.findNormalEquipments());
            req.setAttribute("selectedEquipmentId", intParam(req, "equipmentId", 0));
            req.setAttribute("reports", repairService.listRepairs(userId, ""));
        }
        req.getRequestDispatcher("/repair_list.jsp").forward(req, resp);
    }

    /**
     * 报修列表地址：保留管理员的状态筛选
     */
    private String listUrl(HttpServletRequest req, String status) throws IOException {
        StringBuilder target = new StringBuilder(url(req, "/repair?action=list"));
        if (!status.isEmpty()) {
            target.append("&status=").append(URLEncoder.encode(status, "UTF-8"));
        }
        return target.toString();
    }
}
