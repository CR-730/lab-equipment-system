<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="我的借用 - 高校实验室设备借用与报修管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<c:url var="listUrl" value="/borrow">
    <c:param name="action" value="myList"/>
    <c:param name="status" value="${status}"/>
</c:url>

<div class="page-header">
    <div>
        <h4>我的借用记录</h4>
        <p class="page-sub">查看本人提交的借用申请，待审批状态下可自行取消</p>
    </div>
    <a class="btn btn-primary" href="${pageContext.request.contextPath}/borrow?action=toApply">
        <i class="bi bi-plus-lg me-1"></i>发起借用申请
    </a>
</div>

<!-- 状态筛选 -->
<div class="filter-chips mb-3">
    <a class="btn ${empty status ? 'btn-primary' : 'btn-outline-secondary'}"
       href="${pageContext.request.contextPath}/borrow?action=myList">全部</a>
    <a class="btn ${status == 'PENDING' ? 'btn-primary' : 'btn-outline-secondary'}"
       href="${pageContext.request.contextPath}/borrow?action=myList&amp;status=PENDING">待审批</a>
    <a class="btn ${status == 'BORROWED' ? 'btn-primary' : 'btn-outline-secondary'}"
       href="${pageContext.request.contextPath}/borrow?action=myList&amp;status=BORROWED">已借出</a>
    <a class="btn ${status == 'REJECTED' ? 'btn-primary' : 'btn-outline-secondary'}"
       href="${pageContext.request.contextPath}/borrow?action=myList&amp;status=REJECTED">已驳回</a>
    <a class="btn ${status == 'RETURNED' ? 'btn-primary' : 'btn-outline-secondary'}"
       href="${pageContext.request.contextPath}/borrow?action=myList&amp;status=RETURNED">已归还</a>
    <a class="btn ${status == 'CANCELLED' ? 'btn-primary' : 'btn-outline-secondary'}"
       href="${pageContext.request.contextPath}/borrow?action=myList&amp;status=CANCELLED">已取消</a>
</div>

<div class="card">
    <div class="table-responsive">
        <table class="table table-hover align-middle mb-0">
            <thead>
            <tr>
                <th>设备名称</th>
                <th class="text-center">数量</th>
                <th>借用理由</th>
                <th>申请时间</th>
                <th>预计归还</th>
                <th>实际归还</th>
                <th>状态</th>
                <th>驳回理由</th>
                <th class="text-end">操作</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach items="${pageBean.list}" var="r">
                <tr>
                    <td>
                        <div class="cell-main"><c:out value="${r.equipmentName}"/></div>
                        <div class="cell-sub"><c:out value="${r.equipmentLocation}"/></div>
                    </td>
                    <td class="text-center">${r.borrowQty}</td>
                    <td class="small cell-wrap"><c:out value="${r.reason}"/></td>
                    <td class="text-muted small">
                        <fmt:formatDate value="${r.createdAt}" pattern="yyyy-MM-dd HH:mm"/>
                    </td>
                    <td class="small">${r.expectedReturnDate}</td>
                    <td class="text-muted small"><c:out value="${r.actualReturnDate}" default="-"/></td>
                    <td class="text-nowrap">
                        <c:choose>
                            <c:when test="${r.status == 'PENDING'}"><span class="badge bg-warning text-dark">待审批</span></c:when>
                            <c:when test="${r.status == 'BORROWED'}"><span class="badge bg-primary">已借出</span></c:when>
                            <c:when test="${r.status == 'REJECTED'}"><span class="badge bg-danger">已驳回</span></c:when>
                            <c:when test="${r.status == 'RETURNED'}"><span class="badge bg-success">已归还</span></c:when>
                            <c:otherwise><span class="badge bg-secondary">已取消</span></c:otherwise>
                        </c:choose>
                        <c:if test="${r.overdue}"><span class="badge bg-danger ms-1">已逾期</span></c:if>
                    </td>
                    <td class="small text-danger cell-wrap"><c:out value="${r.rejectReason}" default="-"/></td>
                    <td class="text-end">
                        <c:if test="${r.status == 'PENDING'}">
                            <form class="d-inline" method="post" action="${pageContext.request.contextPath}/borrow?action=cancel"
                                  onsubmit="return confirm('确认取消该借用申请吗？');">
                                <input type="hidden" name="id" value="${r.id}">
                                <button type="submit" class="btn btn-sm btn-outline-danger">取消申请</button>
                            </form>
                        </c:if>
                        <c:if test="${r.status != 'PENDING'}"><span class="text-muted">-</span></c:if>
                    </td>
                </tr>
            </c:forEach>

            <c:if test="${empty pageBean.list}">
                <tr>
                    <td colspan="9" class="text-center text-muted py-5">
                        <i class="bi bi-inbox d-block mb-2" style="font-size: 2rem;"></i>暂无符合条件的借用记录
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
