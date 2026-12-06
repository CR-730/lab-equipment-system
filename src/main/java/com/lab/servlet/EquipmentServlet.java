package com.lab.servlet;

import com.lab.entity.Equipment;
import com.lab.entity.User;
import com.lab.service.EquipmentService;
import com.lab.util.Page;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;

/**
 * 设备台账控制器
 * <p>
 * 统一入口 /equipment，按 action 参数分发：
 * list（设备大厅，所有登录用户可访问）/ toAdd、toEdit、save、toggleStatus、delete（仅管理员）。
 * 管理员专属 action 已由 AuthFilter 统一拦截，本类只处理业务流程。
 */
@WebServlet("/equipment")
public class EquipmentServlet extends BaseServlet {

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
            case "categories":
                categoryList(req, resp);
                break;
            case "addCategory":
                addCategory(req, resp);
                break;
            case "deleteCategory":
                deleteCategory(req, resp);
                break;
            default:
                resp.sendRedirect(url(req, "/equipment?action=list"));
        }
    }

    /**
     * 设备大厅：多条件筛选 + 真分页，翻页参数与筛选条件一并通过页面回填
     */
    private void list(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loginUser = getLoginUser(req);
        if (loginUser == null) {
            resp.sendRedirect(url(req, "/login.jsp"));
            return;
        }

        String keyword = param(req, "keyword");
        String category = param(req, "category");
        String status = param(req, "status");
        int pageNo = intParam(req, "page", 1);
        req.setAttribute("keyword", keyword);
        req.setAttribute("category", category);
        req.setAttribute("status", status);

        try {
            Page<Equipment> pageBean =
                    equipmentService.query(loginUser.getRole(), keyword, category, status, pageNo);
            req.setAttribute("pageBean", pageBean);
            req.setAttribute("categories", equipmentService.listCategories());
        } catch (SQLException e) {
            // 数据库异常时仍返回设备大厅页面，并给出明确提示
            req.setAttribute("error", "数据库访问异常，请确认 MySQL 服务已启动");
            req.setAttribute("pageBean",
                    new Page<>(Collections.<Equipment>emptyList(), 0, 1, EquipmentService.PAGE_SIZE));
            req.setAttribute("categories", Collections.<String>emptyList());
        }
        req.getRequestDispatcher("/equipment_list.jsp").forward(req, resp);
    }

    /**
     * 分类管理页（仅管理员）：展示全部分类及其设备数量
     */
    private void categoryList(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            req.setAttribute("categoryList", equipmentService.categoryStats());
        } catch (SQLException e) {
            req.setAttribute("error", "数据库访问异常，请确认 MySQL 服务已启动");
            req.setAttribute("categoryList", Collections.emptyList());
        }
        req.getRequestDispatcher("/category_list.jsp").forward(req, resp);
    }

    /**
     * 新增分类（管理员）
     */
    private void addCategory(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            equipmentService.addCategory(param(req, "name"));
            flash(req, "分类新增成功");
        } catch (IllegalStateException e) {
            flashError(req, e.getMessage());
        } catch (SQLException e) {
            flashError(req, "数据库访问异常，请稍后重试");
        }
        resp.sendRedirect(url(req, "/equipment?action=categories"));
    }

    /**
     * 删除分类（管理员）：分类下仍有设备时由 Service 拦截
     */
    private void deleteCategory(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            equipmentService.deleteCategory(param(req, "name"));
            flash(req, "分类删除成功");
        } catch (IllegalStateException e) {
            flashError(req, e.getMessage());
        } catch (SQLException e) {
            flashError(req, "数据库访问异常，请稍后重试");
        }
        resp.sendRedirect(url(req, "/equipment?action=categories"));
    }

    /**
     * 跳转新增设备表单
     */
    private void toAdd(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("mode", "add");
        loadCategories(req);
        req.getRequestDispatcher("/equipment_form.jsp").forward(req, resp);
    }

    /**
     * 跳转编辑设备表单（先按 id 查询原设备）
     */
    private void toEdit(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int id = intParam(req, "id", 0);
        try {
            Equipment equipment = id > 0 ? equipmentService.findById(id) : null;
            if (equipment == null) {
                flashError(req, "设备不存在或已被删除");
                resp.sendRedirect(url(req, "/equipment?action=list"));
                return;
            }
            req.setAttribute("mode", "edit");
            req.setAttribute("equipment", equipment);
            loadCategories(req);
            req.getRequestDispatcher("/equipment_form.jsp").forward(req, resp);
        } catch (SQLException e) {
            flashError(req, "数据库访问异常，请稍后重试");
            resp.sendRedirect(url(req, "/equipment?action=list"));
        }
    }

    /**
     * 保存设备（新增或编辑）：校验失败时回填表单并回显错误
     */
    private void save(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int id = intParam(req, "id", 0);
        String name = param(req, "name");
        String category = param(req, "category");
        String location = param(req, "location");
        int totalQty = intParam(req, "totalQty", 0);
        String mode = id > 0 ? "edit" : "add";

        if (totalQty <= 0) {
            showFormError(req, resp, mode, id, name, category, location, totalQty, "设备总数量必须为大于 0 的整数");
            return;
        }

        try {
            if (id > 0) {
                equipmentService.update(id, name, category, location, totalQty);
                flash(req, "设备信息保存成功");
            } else {
                equipmentService.add(name, category, location, totalQty);
                flash(req, "新增设备成功");
            }
            resp.sendRedirect(url(req, "/equipment?action=list"));
        } catch (IllegalStateException e) {
            showFormError(req, resp, mode, id, name, category, location, totalQty, e.getMessage());
        } catch (SQLException e) {
            showFormError(req, resp, mode, id, name, category, location, totalQty, "数据库访问异常，请稍后重试");
        }
    }

    /**
     * 一键上下架：NORMAL <-> OFFLINE（维修中设备由 Service 拦截）
     */
    private void toggleStatus(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            equipmentService.toggleStatus(intParam(req, "id", 0));
            flash(req, "设备状态已切换");
        } catch (IllegalStateException e) {
            flashError(req, e.getMessage());
        } catch (SQLException e) {
            flashError(req, "数据库访问异常，请稍后重试");
        }
        resp.sendRedirect(url(req, "/equipment?action=list"));
    }

    /**
     * 安全删除设备：存在历史记录时拦截并提示改为下架
     */
    private void delete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            equipmentService.delete(intParam(req, "id", 0));
            flash(req, "设备删除成功");
        } catch (IllegalStateException e) {
            flashError(req, e.getMessage());
        } catch (SQLException e) {
            flashError(req, "数据库访问异常，请稍后重试");
        }
        resp.sendRedirect(url(req, "/equipment?action=list"));
    }

    /**
     * 表单校验失败：回填用户输入并转发回设备表单页
     */
    private void showFormError(HttpServletRequest req, HttpServletResponse resp, String mode, int id,
                               String name, String category, String location, int totalQty, String error)
            throws ServletException, IOException {
        Equipment form = new Equipment();
        form.setId(id);
        form.setName(name);
        form.setCategory(category);
        form.setLocation(location);
        form.setTotalQty(totalQty);
        req.setAttribute("mode", mode);
        req.setAttribute("equipment", form);
        req.setAttribute("error", error);
        loadCategories(req);
        req.getRequestDispatcher("/equipment_form.jsp").forward(req, resp);
    }

    /**
     * 为设备表单准备分类下拉数据；数据库异常时退回空列表并提示
     */
    private void loadCategories(HttpServletRequest req) {
        try {
            req.setAttribute("categories", equipmentService.listCategories());
        } catch (SQLException e) {
            req.setAttribute("categories", Collections.<String>emptyList());
            req.setAttribute("error", "数据库访问异常，请确认 MySQL 服务已启动");
        }
    }
}
