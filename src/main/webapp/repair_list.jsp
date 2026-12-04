<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="设备故障报修 - 高校实验室设备管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<!-- 仅学生端显示上方提交故障报修表单，管理员端界面更清爽 -->
<c:if test="${sessionScope.loginUser.role == 'STUDENT'}">
    <div class="card p-4 mb-4">
        <h5 class="fw-bold mb-3">提交设备故障报修</h5>
        <form action="${pageContext.request.contextPath}/repair" method="post">
            <input type="hidden" name="action" value="submit">
            <div class="row g-3 align-items-end">
                <div class="col-md-5">
                    <label for="equipmentId" class="form-label fw-semibold">故障设备 <span class="text-danger">*</span></label>
                    <select id="equipmentId" name="equipmentId" class="form-select" required>
                        <option value="">-- 请选择正常状态设备 --</option>
                        <c:forEach items="${normalEquipments}" var="item">
                            <option value="${item.id}" ${item.id == selectedEquipmentId ? 'selected' : ''}>
                                ${item.name}（${item.location}）
                            </option>
                        </c:forEach>
                    </select>
                </div>
                <div class="col-md-5">
                    <label for="description" class="form-label fw-semibold">故障描述 <span class="text-danger">*</span></label>
                    <input type="text" id="description" name="description" class="form-control" maxlength="255"
                           placeholder="请描述设备故障现象（提交后将自动锁定设备为维修中）" required>
                </div>
                <div class="col-md-2 d-grid">
                    <button type="submit" class="btn btn-warning fw-semibold">提交报修</button>
                </div>
            </div>
        </form>
    </div>
</c:if>

<!-- 报修记录列表 -->
<div class="card p-4">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <h4 class="fw-bold mb-0">
            ${sessionScope.loginUser.role == 'ADMIN' ? '故障报修处理列表' : '我的报修记录'}
        </h4>

        <!-- 管理员端支持按状态筛选 -->
        <c:if test="${sessionScope.loginUser.role == 'ADMIN'}">
            <div class="d-flex gap-2">
                <a href="${pageContext.request.contextPath}/repair?action=list"
                   class="btn btn-sm ${empty status ? 'btn-primary' : 'btn-outline-secondary'}">全部</a>
                <a href="${pageContext.request.contextPath}/repair?action=list&status=PENDING"
                   class="btn btn-sm ${status == 'PENDING' ? 'btn-primary' : 'btn-outline-secondary'}">待维修</a>
                <a href="${pageContext.request.contextPath}/repair?action=list&status=FIXED"
                   class="btn btn-sm ${status == 'FIXED' ? 'btn-primary' : 'btn-outline-secondary'}">已修复</a>
            </div>
        </c:if>
    </div>

    <div class="table-responsive">
        <table class="table table-hover align-middle">
            <thead>
            <tr>
                <th>设备名称</th>
                <c:if test="${sessionScope.loginUser.role == 'ADMIN'}">
                    <th>报修人</th>
                </c:if>
                <th>故障描述</th>
                <th>报修时间</th>
                <th>修复时间</th>
                <th>状态</th>
                <c:if test="${sessionScope.loginUser.role == 'ADMIN'}">
                    <th>操作</th>
                </c:if>
            </tr>
            </thead>
            <tbody>
            <c:if test="${empty reports}">
                <tr>
                    <td colspan="${sessionScope.loginUser.role == 'ADMIN' ? 7 : 5}" class="text-center text-muted py-4">
                        暂无故障报修记录
                    </td>
                </tr>
            </c:if>
            <c:forEach items="${reports}" var="rep">
                <tr>
                    <td>
                        <div class="fw-semibold">${rep.equipmentName}</div>
                        <div class="small text-muted">${rep.equipmentLocation}</div>
                    </td>
                    <c:if test="${sessionScope.loginUser.role == 'ADMIN'}">
                        <td>
                            <div class="fw-semibold">${rep.reporterName}</div>
                            <div class="small text-muted">${rep.reporterUsername}</div>
                        </td>
                    </c:if>
                    <td class="small" style="max-width: 280px;">${rep.description}</td>
                    <td class="small text-muted">
                        <fmt:formatDate value="${rep.createdAt}" pattern="yyyy-MM-dd HH:mm"/>
                    </td>
                    <td class="small text-muted">
                        <c:choose>
                            <c:when test="${not empty rep.fixedAt}">
                                <fmt:formatDate value="${rep.fixedAt}" pattern="yyyy-MM-dd HH:mm"/>
                            </c:when>
                            <c:otherwise>-</c:otherwise>
                        </c:choose>
                    </td>
                    <td style="white-space: nowrap;">
                        <c:choose>
                            <c:when test="${rep.status == 'PENDING'}"><span class="badge bg-warning text-dark">待维修</span></c:when>
                            <c:otherwise><span class="badge bg-success">已修复</span></c:otherwise>
                        </c:choose>
                    </td>
                    <c:if test="${sessionScope.loginUser.role == 'ADMIN'}">
                        <td style="white-space: nowrap;">
                            <c:if test="${rep.status == 'PENDING'}">
                                <form action="${pageContext.request.contextPath}/repair" method="post" class="d-inline"
                                      onsubmit="return confirm('确认该设备已修复并恢复为正常可借状态吗？');">
                                    <input type="hidden" name="action" value="fix">
                                    <input type="hidden" name="id" value="${rep.id}">
                                    <input type="hidden" name="status" value="${status}">
                                    <button type="submit" class="btn btn-success btn-sm">标记已修复</button>
                                </form>
                            </c:if>
                            <c:if test="${rep.status != 'PENDING'}">
                                <span class="text-muted small">已完成</span>
                            </c:if>
                        </td>
                    </c:if>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</div>

</div><!-- 闭合 header.jsp 中打开的 .container -->
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
