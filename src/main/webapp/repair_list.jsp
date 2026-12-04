<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="故障报修 - 高校实验室设备借用与报修管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<c:set var="isAdmin" value="${sessionScope.loginUser.role == 'ADMIN'}"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<div class="page-header">
    <div>
        <h4>${isAdmin ? '报修处理' : '故障报修'}</h4>
        <p class="page-sub">
            ${isAdmin ? '设备修复后标记“已修复”，设备自动恢复为正常可借状态'
                      : '提交报修后设备自动转为“维修中”并暂停外借'}
        </p>
    </div>
</div>

<!-- 学生端：提交故障报修表单 -->
<c:if test="${not isAdmin}">
    <div class="card p-4 mb-4">
        <form class="row g-3 align-items-end" method="post" action="${ctx}/repair?action=submit">
            <div class="col-md-5">
                <label class="form-label" for="equipmentId">故障设备</label>
                <select class="form-select" id="equipmentId" name="equipmentId" required>
                    <option value="">-- 请选择 --</option>
                    <c:forEach items="${normalEquipments}" var="item">
                        <option value="${item.id}" ${item.id == selectedEquipmentId ? 'selected' : ''}>
                            <c:out value="${item.name}"/>（<c:out value="${item.location}"/>）
                        </option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-md-5">
                <label class="form-label" for="description">故障描述</label>
                <input type="text" class="form-control" id="description" name="description" maxlength="255"
                       placeholder="请描述故障现象" required>
            </div>
            <div class="col-md-2 d-grid">
                <button type="submit" class="btn btn-warning">提交报修</button>
            </div>
        </form>
    </div>
</c:if>

<!-- 管理员端：按状态筛选 -->
<c:if test="${isAdmin}">
    <div class="filter-chips mb-3">
        <a class="btn ${empty status ? 'btn-primary' : 'btn-outline-secondary'}" href="${ctx}/repair?action=list">全部</a>
        <a class="btn ${status == 'PENDING' ? 'btn-primary' : 'btn-outline-secondary'}"
           href="${ctx}/repair?action=list&amp;status=PENDING">待维修</a>
        <a class="btn ${status == 'FIXED' ? 'btn-primary' : 'btn-outline-secondary'}"
           href="${ctx}/repair?action=list&amp;status=FIXED">已修复</a>
    </div>
</c:if>

<!-- 报修记录列表 -->
<div class="card">
    <div class="table-responsive">
        <table class="table table-hover align-middle mb-0">
            <thead>
            <tr>
                <th>设备名称</th>
                <c:if test="${isAdmin}"><th>报修人</th></c:if>
                <th>故障描述</th>
                <th>报修时间</th>
                <th>修复时间</th>
                <th>状态</th>
                <c:if test="${isAdmin}"><th class="text-end">操作</th></c:if>
            </tr>
            </thead>
            <tbody>
            <c:forEach items="${reports}" var="rep">
                <tr>
                    <td>
                        <div class="cell-main"><c:out value="${rep.equipmentName}"/></div>
                        <div class="cell-sub"><c:out value="${rep.equipmentLocation}"/></div>
                    </td>
                    <c:if test="${isAdmin}">
                        <td>
                            <div class="cell-main"><c:out value="${rep.reporterName}"/></div>
                            <div class="cell-sub"><c:out value="${rep.reporterUsername}"/></div>
                        </td>
                    </c:if>
                    <td class="small cell-wrap"><c:out value="${rep.description}"/></td>
                    <td class="text-muted small">
                        <fmt:formatDate value="${rep.createdAt}" pattern="yyyy-MM-dd HH:mm"/>
                    </td>
                    <td class="text-muted small">
                        <c:choose>
                            <c:when test="${not empty rep.fixedAt}">
                                <fmt:formatDate value="${rep.fixedAt}" pattern="yyyy-MM-dd HH:mm"/>
                            </c:when>
                            <c:otherwise>-</c:otherwise>
                        </c:choose>
                    </td>
                    <td class="text-nowrap">
                        <c:choose>
                            <c:when test="${rep.status == 'PENDING'}"><span class="badge bg-warning text-dark">待维修</span></c:when>
                            <c:otherwise><span class="badge bg-success">已修复</span></c:otherwise>
                        </c:choose>
                    </td>
                    <c:if test="${isAdmin}">
                        <td class="text-end">
                            <c:if test="${rep.status == 'PENDING'}">
                                <form class="d-inline" method="post" action="${ctx}/repair?action=fix"
                                      onsubmit="return confirm('确认该设备已修复并恢复为正常可借状态吗？');">
                                    <input type="hidden" name="id" value="${rep.id}">
                                    <input type="hidden" name="status" value="${status}">
                                    <button type="submit" class="btn btn-sm btn-success">标记已修复</button>
                                </form>
                            </c:if>
                            <c:if test="${rep.status != 'PENDING'}"><span class="text-muted">-</span></c:if>
                        </td>
                    </c:if>
                </tr>
            </c:forEach>

            <c:if test="${empty reports}">
                <tr>
                    <td colspan="${isAdmin ? 7 : 5}" class="text-center text-muted py-5">
                        <i class="bi bi-inbox d-block mb-2" style="font-size: 2rem;"></i>暂无故障报修记录
                    </td>
                </tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/common/footer.jsp" %>
