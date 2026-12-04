package com.lab.servlet;

import com.lab.entity.Equipment;
import com.lab.entity.User;
import com.lab.service.EquipmentService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * 设备台账控制器（成员 A 负责）
 * <p>
 * 统一入口 /equipment，按 action 参数分发：
 * list（设备大厅，登录可访问）/ toAdd、toEdit、save、toggleStatus、delete（仅管理员）。
 * 管理员专属 action 已由 AuthFilter 统一拦截，本类只处理业务流程。
 */
@WebServlet("/equipment")
public class EquipmentServlet extends HttpServlet {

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
        String action = req.getParameter("action");
        if (action == null) {
            action = "list";
        }
        switch (action) {
            case "list":
                list(req, resp);
                break;
            case "toAdd":
                toAdd(req, resp);
                break;
            case "toEdit":
                toEdit(req, resp);
                break;
            case "save":
                save(req, resp);
                break;
            case "toggleStatus":
                toggleStatus(req, resp);
                break;
            case "delete":
                delete(req, resp);
                break;
            default:
                resp.sendRedirect(req.getContextPath() + "/equipment?action=list");
        }
    }

    /**
     * 设备大厅：多条件筛选 + 真分页，翻页参数与筛选条件一并通过页面回填
     */
    private void list(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loginUser = (User) req.getSession().getAttribute("loginUser");
        if (loginUser == null) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return;
        }

        String keyword = trim(req.getParameter("keyword"));
        String category = trim(req.getParameter("category"));
        String status = trim(req.getParameter("status"));
        int pageNo = parsePage(req.getParameter("page"));

        try {
            EquipmentService.EquipmentPage pageData =
                    equipmentService.query(loginUser.getRole(), keyword, category, status, pageNo);
            req.setAttribute("pageBean", pageData);
            req.setAttribute("keyword", keyword);
            req.setAttribute("category", category);
            req.setAttribute("status", status);
            req.getRequestDispatcher("/equipment_list.jsp").forward(req, resp);
        } catch (SQLException e) {
            // 数据库异常时仍返回设备大厅页面，并给出明确提示
            req.setAttribute("error", "数据库访问异常，请确认 MySQL 服务已启动");
            req.setAttribute("pageBean", new EquipmentService.EquipmentPage(
                    java.util.Collections.emptyList(), 1, 1, 0, EquipmentService.PAGE_SIZE));
            req.setAttribute("keyword", keyword);
            req.setAttribute("category", category);
            req.setAttribute("status", status);
            req.getRequestDispatcher("/equipment_list.jsp").forward(req, resp);
        }
    }

    /**
     * 跳转新增设备表单
     */
    private void toAdd(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("mode", "add");
        req.getRequestDispatcher("/equipment_form.jsp").forward(req, resp);
    }

    /**
     * 跳转编辑设备表单（先按 id 查询原设备）
     */
    private void toEdit(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer id = parseInt(req.getParameter("id"));
        if (id == null) {
            flash(req, "flashError", "缺少设备编号");
            resp.sendRedirect(req.getContextPath() + "/equipment?action=list");
            return;
        }
        try {
            Equipment equipment = equipmentService.findById(id);
            if (equipment == null) {
                flash(req, "flashError", "设备不存在或已被删除");
                resp.sendRedirect(req.getContextPath() + "/equipment?action=list");
                return;
            }
            req.setAttribute("mode", "edit");
            req.setAttribute("equipment", equipment);
            req.getRequestDispatcher("/equipment_form.jsp").forward(req, resp);
        } catch (SQLException e) {
            flash(req, "flashError", "数据库访问异常，请稍后重试");
            resp.sendRedirect(req.getContextPath() + "/equipment?action=list");
        }
    }

    /**
     * 保存设备（新增或编辑）：校验失败时回填表单并回显错误
     */
    private void save(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer id = parseInt(req.getParameter("id"));
        String name = trim(req.getParameter("name"));
        String category = trim(req.getParameter("category"));
        String location = trim(req.getParameter("location"));
        String totalQtyText = trim(req.getParameter("totalQty"));
        String mode = id == null ? "add" : "edit";

        Integer totalQty = parseInt(totalQtyText);
        if (totalQty == null) {
            showFormError(req, resp, mode, id, name, category, location, totalQtyText, "总数量必须为整数");
            return;
        }

        try {
            if (id == null) {
                equipmentService.add(name, category, location, totalQty);
                flash(req, "flashMsg", "新增设备成功");
            } else {
                equipmentService.update(id, name, category, location, totalQty);
                flash(req, "flashMsg", "设备信息保存成功");
            }
            resp.sendRedirect(req.getContextPath() + "/equipment?action=list");
        } catch (IllegalStateException e) {
            showFormError(req, resp, mode, id, name, category, location, totalQtyText, e.getMessage());
        } catch (SQLException e) {
            showFormError(req, resp, mode, id, name, category, location, totalQtyText,
                    "数据库访问异常，请稍后重试");
        }
    }

    /**
     * 一键上下架：NORMAL <-> OFFLINE（维修中设备由 Service 拦截）
     */
    private void toggleStatus(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer id = parseInt(req.getParameter("id"));
        try {
            if (id == null) {
                throw new IllegalStateException("缺少设备编号");
            }
            equipmentService.toggleStatus(id);
            flash(req, "flashMsg", "设备状态已切换");
        } catch (IllegalStateException e) {
            flash(req, "flashError", e.getMessage());
        } catch (SQLException e) {
            flash(req, "flashError", "数据库访问异常，请稍后重试");
        }
        resp.sendRedirect(req.getContextPath() + "/equipment?action=list");
    }

    /**
     * 安全删除设备：存在历史记录时拦截并提示改为下架
     */
    private void delete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer id = parseInt(req.getParameter("id"));
        try {
            if (id == null) {
                throw new IllegalStateException("缺少设备编号");
            }
            equipmentService.delete(id);
            flash(req, "flashMsg", "设备删除成功");
        } catch (IllegalStateException e) {
            flash(req, "flashError", e.getMessage());
        } catch (SQLException e) {
            flash(req, "flashError", "数据库访问异常，请稍后重试");
        }
        resp.sendRedirect(req.getContextPath() + "/equipment?action=list");
    }

    /**
     * 表单校验失败：回填用户输入并转发回设备表单页
     */
    private void showFormError(HttpServletRequest req, HttpServletResponse resp, String mode, Integer id,
                               String name, String category, String location, String totalQtyText, String error)
            throws ServletException, IOException {
        Equipment form = new Equipment();
        form.setId(id);
        form.setName(name);
        form.setCategory(category);
        form.setLocation(location);
        try {
            form.setTotalQty(totalQtyText == null ? null : Integer.valueOf(totalQtyText));
        } catch (NumberFormatException ignored) {
            // 输入非数字时保持 null，页面显示空值
        }
        req.setAttribute("mode", mode);
        req.setAttribute("equipment", form);
        req.setAttribute("error", error);
        req.getRequestDispatcher("/equipment_form.jsp").forward(req, resp);
    }

    /**
     * 解析整数参数，非法或缺失返回 null
     */
    private Integer parseInt(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 解析页码参数，默认第 1 页
     */
    private int parsePage(String value) {
        Integer page = parseInt(value);
        return page == null || page < 1 ? 1 : page;
    }

    /**
     * 去除首尾空格，null 转为空串，便于 JSP 回填与分页链接拼接
     */
    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    /**
     * 通过 Session 传递一次性提示（重定向后展示）
     */
    private void flash(HttpServletRequest req, String key, String message) {
        req.getSession().setAttribute(key, message);
    }
}
