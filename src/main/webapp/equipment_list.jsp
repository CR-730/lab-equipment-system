<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="设备大厅 - 高校实验室设备借用与报修管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<%-- 翻页链接基于当前筛选条件生成，保证翻页不丢失搜索条件 --%>
<c:url var="listUrl" value="/equipment">
    <c:param name="action" value="list"/>
    <c:param name="keyword" value="${keyword}"/>
    <c:param name="category" value="${category}"/>
    <c:param name="status" value="${status}"/>
</c:url>
<c:set var="isAdmin" value="${sessionScope.loginUser.role == 'ADMIN'}"/>

<div class="page-header">
    <div>
        <h4>设备大厅</h4>
        <p class="page-sub">按名称、分类、状态检索设备，翻页自动保留筛选条件</p>
    </div>
    <c:if test="${isAdmin}">
        <a class="btn btn-primary" href="${pageContext.request.contextPath}/equipment?action=toAdd">
            <i class="bi bi-plus-lg me-1"></i>新增设备
        </a>
    </c:if>
</div>

<!-- 筛选栏 -->
<div class="card p-3 mb-3">
    <form class="row g-2 align-items-end" method="get" action="${pageContext.request.contextPath}/equipment">
        <input type="hidden" name="action" value="list">
        <div class="col-md-4">
            <label class="form-label small text-muted mb-1" for="keyword">设备名称</label>
            <input type="text" class="form-control" id="keyword" name="keyword" maxlength="60"
                   value="<c:out value='${keyword}'/>" placeholder="输入名称关键字，如：示波器">
        </div>
        <div class="col-md-3">
            <label class="form-label small text-muted mb-1" for="category">设备分类</label>
            <select class="form-select" id="category" name="category">
                <option value="">全部分类</option>
                <option value="开发板" ${category == '开发板' ? 'selected' : ''}>开发板</option>
                <option value="仪器仪表" ${category == '仪器仪表' ? 'selected' : ''}>仪器仪表</option>
                <option value="影音设备" ${category == '影音设备' ? 'selected' : ''}>影音设备</option>
                <option value="其他" ${category == '其他' ? 'selected' : ''}>其他</option>
            </select>
        </div>
        <div class="col-md-2">
            <label class="form-label small text-muted mb-1" for="status">设备状态</label>
            <select class="form-select" id="status" name="status">
                <option value="">全部状态</option>
                <option value="NORMAL" ${status == 'NORMAL' ? 'selected' : ''}>正常</option>
                <option value="REPAIRING" ${status == 'REPAIRING' ? 'selected' : ''}>维修中</option>
                <c:if test="${isAdmin}">
                    <option value="OFFLINE" ${status == 'OFFLINE' ? 'selected' : ''}>已下架</option>
                </c:if>
            </select>
        </div>
        <div class="col-md-3 d-flex gap-2">
            <button type="submit" class="btn btn-primary flex-fill"><i class="bi bi-search me-1"></i>搜索</button>
            <a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/equipment?action=list">重置</a>
        </div>
    </form>
</div>

<!-- 设备列表 -->
<div class="card">
    <div class="table-responsive">
        <table class="table table-hover align-middle mb-0">
            <thead>
            <tr>
                <th style="width: 64px;">编号</th>
                <th>设备名称</th>
                <th>分类</th>
                <th>存放位置</th>
                <th class="text-center">总量</th>
                <th class="text-center">可用</th>
                <th class="text-center">状态</th>
                <th class="text-end" style="min-width: 230px;">操作</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach items="${pageBean.list}" var="item">
                <tr>
                    <td class="text-muted">${item.id}</td>
                    <td class="cell-main"><c:out value="${item.name}"/></td>
                    <td><span class="chip"><c:out value="${item.category}"/></span></td>
                    <td class="text-muted small"><c:out value="${item.location}"/></td>
                    <td class="text-center">${item.totalQty}</td>
                    <td class="text-center">
                        <span class="badge ${item.availableQty gt 0 ? 'bg-success' : 'bg-danger'}">${item.availableQty}</span>
                    </td>
                    <td class="text-center">
                        <c:choose>
                            <c:when test="${item.status == 'NORMAL'}"><span class="badge bg-success">正常</span></c:when>
                            <c:when test="${item.status == 'REPAIRING'}"><span class="badge bg-warning text-dark">维修中</span></c:when>
                            <c:otherwise><span class="badge bg-secondary">已下架</span></c:otherwise>
                        </c:choose>
                    </td>
                    <td class="text-end">
                        <!-- 管理员：维护设备台账 -->
                        <c:if test="${isAdmin}">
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
                        </c:if>

                        <!-- 学生：申请借用 / 故障报修 -->
                        <c:if test="${not isAdmin}">
                            <c:choose>
                                <c:when test="${item.status == 'NORMAL' and item.availableQty gt 0}">
                                    <a class="btn btn-sm btn-primary"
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
                        </c:if>
                    </td>
                </tr>
            </c:forEach>

            <c:if test="${empty pageBean.list}">
                <tr>
                    <td colspan="8" class="text-center text-muted py-5">
                        <i class="bi bi-inbox d-block mb-2" style="font-size: 2rem;"></i>没有符合条件的设备
                    </td>
                </tr>
            </c:if>
            </tbody>
        </table>
    </div>

    <div class="card-body border-top">
        <%@ include file="/common/pagination.jsp" %>
    </div>
</div>

<%@ include file="/common/footer.jsp" %>
