<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="分类管理 - 高校实验室设备借用与报修管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<div class="page-header">
    <div>
        <h4>分类管理</h4>
        <p class="page-sub">维护设备分类字典，新增/编辑设备时的分类下拉即取自此列表；分类下仍有设备时不可删除</p>
    </div>
    <a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/equipment?action=list">
        <i class="bi bi-arrow-left me-1"></i>返回设备大厅
    </a>
</div>

<div class="row g-4">
    <%-- 新增分类 --%>
    <div class="col-lg-4">
        <div class="card p-4">
            <h6 class="profile-block-title">新增分类</h6>
            <form method="post" action="${pageContext.request.contextPath}/equipment?action=addCategory">
                <div class="mb-3">
                    <label class="form-label" for="name">分类名称</label>
                    <input type="text" class="form-control" id="name" name="name" required maxlength="30"
                           placeholder="如：传感器模块">
                </div>
                <button type="submit" class="btn btn-primary w-100">
                    <i class="bi bi-plus-lg me-1"></i>添加分类
                </button>
            </form>
            <p class="text-muted mt-3 mb-0" style="font-size: 12.5px;">
                分类名称最多 30 个字符，且不可与已有分类重名。
            </p>
        </div>
    </div>

    <%-- 分类列表 --%>
    <div class="col-lg-8">
        <div class="card">
            <div class="card-header d-flex justify-content-between align-items-center">
                <span>全部分类</span>
                <span class="badge bg-secondary">共 ${fn:length(categoryList)} 个</span>
            </div>
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead>
                    <tr>
                        <th style="width: 80px;">序号</th>
                        <th>分类名称</th>
                        <th class="text-center" style="width: 120px;">设备数量</th>
                        <th class="text-end" style="width: 120px;">操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach items="${categoryList}" var="cat" varStatus="st">
                        <tr>
                            <td class="text-muted">${st.index + 1}</td>
                            <td class="cell-main"><c:out value="${cat.name}"/></td>
                            <td class="text-center">
                                <span class="badge ${cat.equipmentCount gt 0 ? 'bg-primary' : 'bg-secondary'}">
                                    ${cat.equipmentCount}
                                </span>
                            </td>
                            <td class="text-end">
                                <c:choose>
                                    <c:when test="${cat.equipmentCount gt 0}">
                                        <button class="btn btn-sm btn-outline-secondary" disabled
                                                title="该分类下仍有 ${cat.equipmentCount} 台设备，请先调整设备分类后再删除">删除</button>
                                    </c:when>
                                    <c:otherwise>
                                        <form class="d-inline" method="post"
                                              action="${pageContext.request.contextPath}/equipment?action=deleteCategory"
                                              onsubmit="return confirm('确定要删除分类“${cat.name}”吗？');">
                                            <input type="hidden" name="name" value="<c:out value='${cat.name}'/>">
                                            <button class="btn btn-sm btn-outline-danger">删除</button>
                                        </form>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>

                    <c:if test="${empty categoryList}">
                        <tr>
                            <td colspan="4" class="text-center text-muted py-5">
                                <i class="bi bi-inbox d-block mb-2" style="font-size: 2rem;"></i>暂无分类，请先在左侧添加
                            </td>
                        </tr>
                    </c:if>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</div>

<%@ include file="/common/footer.jsp" %>
