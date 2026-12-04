<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="我的借用记录 - 高校实验室设备管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<div class="card p-4">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <h4 class="fw-bold mb-0">我的借用记录</h4>
        <a href="${pageContext.request.contextPath}/borrow?action=toApply" class="btn btn-primary btn-sm px-3">
            + 发起借用申请
        </a>
    </div>

    <!-- 状态筛选栏 -->
    <div class="d-flex flex-wrap gap-2 mb-3">
        <a href="${pageContext.request.contextPath}/borrow?action=myList"
           class="btn btn-sm ${empty status ? 'btn-primary' : 'btn-outline-secondary'}">全部</a>
        <a href="${pageContext.request.contextPath}/borrow?action=myList&status=PENDING"
           class="btn btn-sm ${status == 'PENDING' ? 'btn-primary' : 'btn-outline-secondary'}">待审批</a>
        <a href="${pageContext.request.contextPath}/borrow?action=myList&status=BORROWED"
           class="btn btn-sm ${status == 'BORROWED' ? 'btn-primary' : 'btn-outline-secondary'}">已借出</a>
        <a href="${pageContext.request.contextPath}/borrow?action=myList&status=REJECTED"
           class="btn btn-sm ${status == 'REJECTED' ? 'btn-primary' : 'btn-outline-secondary'}">已驳回</a>
        <a href="${pageContext.request.contextPath}/borrow?action=myList&status=RETURNED"
           class="btn btn-sm ${status == 'RETURNED' ? 'btn-primary' : 'btn-outline-secondary'}">已归还</a>
        <a href="${pageContext.request.contextPath}/borrow?action=myList&status=CANCELLED"
           class="btn btn-sm ${status == 'CANCELLED' ? 'btn-primary' : 'btn-outline-secondary'}">已取消</a>
    </div>

    <div class="table-responsive">
        <table class="table table-hover align-middle">
            <thead>
            <tr>
                <th>设备名称</th>
                <th>数量</th>
                <th>借用理由</th>
                <th>申请时间</th>
                <th>预计归还</th>
                <th>实际归还</th>
                <th>状态</th>
                <th>驳回理由</th>
                <th>操作</th>
            </tr>
            </thead>
            <tbody>
            <c:if test="${empty records}">
                <tr>
                    <td colspan="9" class="text-center text-muted py-4">暂无符合条件的借用记录</td>
                </tr>
            </c:if>
            <c:forEach items="${records}" var="r">
                <tr>
                    <td>
                        <div class="fw-semibold">${r.equipmentName}</div>
                        <div class="small text-muted">${r.equipmentLocation}</div>
                    </td>
                    <td>${r.borrowQty}</td>
                    <td class="small" style="max-width: 220px;">${r.reason}</td>
                    <td class="small text-muted">
                        <fmt:formatDate value="${r.createdAt}" pattern="yyyy-MM-dd HH:mm"/>
                    </td>
                    <td class="small">${r.expectedReturnDate}</td>
                    <td class="small text-muted">
                        <c:out value="${r.actualReturnDate}" default="-"/>
                    </td>
                    <td style="white-space: nowrap;">
                        <c:choose>
                            <c:when test="${r.status == 'PENDING'}"><span class="badge bg-warning text-dark">待审批</span></c:when>
                            <c:when test="${r.status == 'BORROWED'}"><span class="badge bg-primary">已借出</span></c:when>
                            <c:when test="${r.status == 'REJECTED'}"><span class="badge bg-danger">已驳回</span></c:when>
                            <c:when test="${r.status == 'RETURNED'}"><span class="badge bg-success">已归还</span></c:when>
                            <c:otherwise><span class="badge bg-secondary">已取消</span></c:otherwise>
                        </c:choose>
                        <c:if test="${r.overdue}">
                            <span class="badge bg-danger ms-1">已逾期</span>
                        </c:if>
                    </td>
                    <td class="small text-danger" style="max-width: 180px;">
                        <c:out value="${r.rejectReason}" default="-"/>
                    </td>
                    <td style="white-space: nowrap;">
                        <c:if test="${r.status == 'PENDING'}">
                            <form action="${pageContext.request.contextPath}/borrow" method="post" class="d-inline"
                                  onsubmit="return confirm('确认取消该借用申请吗？');">
                                <input type="hidden" name="action" value="cancel">
                                <input type="hidden" name="id" value="${r.id}">
                                <input type="hidden" name="status" value="${status}">
                                <input type="hidden" name="page" value="${page}">
                                <button type="submit" class="btn btn-outline-danger btn-sm">取消申请</button>
                            </form>
                        </c:if>
                        <c:if test="${r.status != 'PENDING'}">
                            <span class="text-muted small">-</span>
                        </c:if>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>

    <!-- 真分页导航（保留状态筛选条件） -->
    <div class="d-flex justify-content-between align-items-center mt-3">
        <div class="small text-muted">共 ${totalCount} 条记录，第 ${page} / ${totalPages} 页</div>
        <nav>
            <ul class="pagination pagination-sm mb-0">
                <li class="page-item ${page <= 1 ? 'disabled' : ''}">
                    <a class="page-link"
                       href="${pageContext.request.contextPath}/borrow?action=myList&status=${status}&page=${page - 1}">上一页</a>
                </li>
                <c:forEach begin="1" end="${totalPages}" var="p">
                    <li class="page-item ${p == page ? 'active' : ''}">
                        <a class="page-link"
                           href="${pageContext.request.contextPath}/borrow?action=myList&status=${status}&page=${p}">${p}</a>
                    </li>
                </c:forEach>
                <li class="page-item ${page >= totalPages ? 'disabled' : ''}">
                    <a class="page-link"
                       href="${pageContext.request.contextPath}/borrow?action=myList&status=${status}&page=${page + 1}">下一页</a>
                </li>
            </ul>
        </nav>
    </div>
</div>

</div><!-- 闭合 header.jsp 中打开的 .container -->
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
