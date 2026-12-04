<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="设备大厅 - 高校实验室设备借用与报修管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<c:if test="${not empty sessionScope.flashMsg}">
    <div class="alert alert-success alert-dismissible fade show">
        <c:out value="${sessionScope.flashMsg}"/>
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
    <c:remove var="flashMsg" scope="session"/>
</c:if>
<c:if test="${not empty sessionScope.flashError}">
    <div class="alert alert-danger alert-dismissible fade show">
        <c:out value="${sessionScope.flashError}"/>
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
    <c:remove var="flashError" scope="session"/>
</c:if>

<div class="d-flex justify-content-between align-items-center mb-3">
    <div>
        <h4 class="fw-bold mb-0">设备大厅</h4>
        <div class="small text-muted">支持名称模糊搜索、分类与状态筛选，翻页自动保留筛选条件</div>
    </div>
    <c:if test="${sessionScope.loginUser.role == 'ADMIN'}">
        <a class="btn btn-primary" href="${pageContext.request.contextPath}/equipment?action=toAdd">+ 新增设备</a>
    </c:if>
</div>

<div class="card p-3 mb-3">
    <form class="row g-2 align-items-end" method="get" action="${pageContext.request.contextPath}/equipment">
        <input type="hidden" name="action" value="list">
        <div class="col-md-4">
            <label class="form-label small text-muted mb-1">设备名称</label>
            <input type="text" class="form-control" name="keyword" maxlength="60"
                   value="<c:out value='${keyword}'/>" placeholder="输入名称关键字，如：示波器">
        </div>
        <div class="col-md-3">
            <label class="form-label small text-muted mb-1">设备分类</label>
            <select class="form-select" name="category">
                <option value="">全部分类</option>
                <option value="开发板" ${category == '开发板' ? 'selected' : ''}>开发板</option>
                <option value="仪器仪表" ${category == '仪器仪表' ? 'selected' : ''}>仪器仪表</option>
                <option value="影音设备" ${category == '影音设备' ? 'selected' : ''}>影音设备</option>
                <option value="其他" ${category == '其他' ? 'selected' : ''}>其他</option>
            </select>
        </div>
        <div class="col-md-2">
            <label class="form-label small text-muted mb-1">设备状态</label>
            <select class="form-select" name="status">
                <option value="">全部状态</option>
                <option value="NORMAL" ${status == 'NORMAL' ? 'selected' : ''}>正常</option>
                <option value="REPAIRING" ${status == 'REPAIRING' ? 'selected' : ''}>维修中</option>
                <c:if test="${sessionScope.loginUser.role == 'ADMIN'}">
                    <option value="OFFLINE" ${status == 'OFFLINE' ? 'selected' : ''}>已下架</option>
                </c:if>
            </select>
        </div>
        <div class="col-md-3 d-flex gap-2">
            <button type="submit" class="btn btn-primary flex-fill">搜索</button>
            <a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/equipment?action=list">重置</a>
        </div>
    </form>
</div>

<div class="card">
    <div class="table-responsive">
        <table class="table table-hover align-middle mb-0">
            <thead>
            <tr>
                <th style="width: 60px;">编号</th>
                <th>设备名称</th>
                <th>分类</th>
                <th>存放位置</th>
                <th class="text-center">总量</th>
                <th class="text-center">可用</th>
                <th class="text-center">状态</th>
                <th class="text-end" style="min-width: 220px;">操作</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach items="${pageBean.list}" var="item">
                <tr>
                    <td class="text-muted">${item.id}</td>
                    <td class="fw-semibold"><c:out value="${item.name}"/></td>
                    <td><span class="badge bg-light text-dark"><c:out value="${item.category}"/></span></td>
                    <td class="text-muted small"><c:out value="${item.location}"/></td>
                    <td class="text-center">${item.totalQty}</td>
                    <td class="text-center">
                        <c:choose>
                            <c:when test="${item.availableQty gt 0}">
                                <span class="badge bg-success">${item.availableQty}</span>
                            </c:when>
                            <c:otherwise>
                                <span class="badge bg-danger">0</span>
                            </c:otherwise>
                        </c:choose>
                    </td>
                    <td class="text-center">
                        <c:choose>
                            <c:when test="${item.status == 'NORMAL'}">
                                <span class="badge bg-success">正常</span>
                            </c:when>
                            <c:when test="${item.status == 'REPAIRING'}">
                                <span class="badge bg-warning text-dark">维修中</span>
                            </c:when>
                            <c:otherwise>
                                <span class="badge bg-secondary">已下架</span>
                            </c:otherwise>
                        </c:choose>
                    </td>
                    <td class="text-end">
                        <c:choose>
                            <c:when test="${sessionScope.loginUser.role == 'ADMIN'}">
                                <a class="btn btn-sm btn-outline-primary"
                                   href="${pageContext.request.contextPath}/equipment?action=toEdit&amp;id=${item.id}">编辑</a>

                                <c:choose>
                                    <c:when test="${item.status == 'REPAIRING'}">
                                        <button class="btn btn-sm btn-outline-secondary" disabled
                                                title="维修中的设备请先在报修模块标记已修复">上下架</button>
                                    </c:when>
                                    <c:otherwise>
                                        <form class="d-inline" method="post"
                                              action="${pageContext.request.contextPath}/equipment?action=toggleStatus">
                                            <input type="hidden" name="id" value="${item.id}">
                                            <button class="btn btn-sm btn-outline-warning">
                                                <c:choose>
                                                    <c:when test="${item.status == 'NORMAL'}">下架</c:when>
                                                    <c:otherwise>上架</c:otherwise>
                                                </c:choose>
                                            </button>
                                        </form>
                                    </c:otherwise>
                                </c:choose>

                                <form class="d-inline" method="post"
                                      action="${pageContext.request.contextPath}/equipment?action=delete"
                                      onsubmit="return confirm('确定要删除该设备吗？存在历史借用/报修记录的设备将无法删除。');">
                                    <input type="hidden" name="id" value="${item.id}">
                                    <button class="btn btn-sm btn-outline-danger">删除</button>
                                </form>
                            </c:when>
                            <c:otherwise>
                                <c:choose>
                                    <c:when test="${item.status == 'NORMAL' and item.availableQty gt 0}">
                                        <a class="btn btn-sm btn-success"
                                           href="${pageContext.request.contextPath}/borrow?action=toApply&amp;equipmentId=${item.id}">申请借用</a>
                                    </c:when>
                                    <c:otherwise>
                                        <button class="btn btn-sm btn-secondary" disabled>申请借用</button>
                                    </c:otherwise>
                                </c:choose>

                                <c:choose>
                                    <c:when test="${item.status == 'NORMAL'}">
                                        <a class="btn btn-sm btn-outline-warning"
                                           href="${pageContext.request.contextPath}/repair?action=list&amp;equipmentId=${item.id}">报修</a>
                                    </c:when>
                                    <c:otherwise>
                                        <button class="btn btn-sm btn-outline-secondary" disabled>报修</button>
                                    </c:otherwise>
                                </c:choose>
                            </c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>

            <c:if test="${empty pageBean.list}">
                <tr>
                    <td colspan="8" class="text-center text-muted py-5">没有符合条件的设备</td>
                </tr>
            </c:if>
            </tbody>
        </table>
    </div>

    <div class="card-body d-flex flex-wrap justify-content-between align-items-center gap-2">
        <span class="small text-muted">
            共 ${pageBean.total} 条记录，第 ${pageBean.page} / ${pageBean.totalPages} 页
        </span>

        <nav aria-label="设备分页">
            <ul class="pagination pagination-sm mb-0">
                <li class="page-item ${pageBean.page <= 1 ? 'disabled' : ''}">
                    <c:url var="prevUrl" value="/equipment">
                        <c:param name="action" value="list"/>
                        <c:param name="keyword" value="${keyword}"/>
                        <c:param name="category" value="${category}"/>
                        <c:param name="status" value="${status}"/>
                        <c:param name="page" value="${pageBean.page - 1}"/>
                    </c:url>
                    <a class="page-link" href="${pageBean.page <= 1 ? '#' : prevUrl}">上一页</a>
                </li>

                <c:forEach begin="1" end="${pageBean.totalPages}" var="p">
                    <li class="page-item ${p == pageBean.page ? 'active' : ''}">
                        <c:url var="pageUrl" value="/equipment">
                            <c:param name="action" value="list"/>
                            <c:param name="keyword" value="${keyword}"/>
                            <c:param name="category" value="${category}"/>
                            <c:param name="status" value="${status}"/>
                            <c:param name="page" value="${p}"/>
                        </c:url>
                        <a class="page-link" href="${pageUrl}">${p}</a>
                    </li>
                </c:forEach>

                <li class="page-item ${pageBean.page >= pageBean.totalPages ? 'disabled' : ''}">
                    <c:url var="nextUrl" value="/equipment">
                        <c:param name="action" value="list"/>
                        <c:param name="keyword" value="${keyword}"/>
                        <c:param name="category" value="${category}"/>
                        <c:param name="status" value="${status}"/>
                        <c:param name="page" value="${pageBean.page + 1}"/>
                    </c:url>
                    <a class="page-link" href="${pageBean.page >= pageBean.totalPages ? '#' : nextUrl}">下一页</a>
                </li>
            </ul>
        </nav>
    </div>
</div>

</div><!-- 闭合 header.jsp 中打开的 .container -->
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
