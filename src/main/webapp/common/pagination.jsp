<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 通用真分页导航：调用方需先准备 listUrl（带筛选条件的列表地址）与 pageBean（com.lab.util.Page） --%>
<div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mt-3">
    <span class="small text-muted">共 ${pageBean.total} 条记录，第 ${pageBean.page} / ${pageBean.totalPages} 页</span>
    <c:if test="${pageBean.totalPages gt 1}">
        <nav aria-label="分页导航">
            <ul class="pagination pagination-sm mb-0">
                <li class="page-item ${pageBean.page <= 1 ? 'disabled' : ''}">
                    <c:url var="pageUrl" value="${listUrl}"><c:param name="page" value="${pageBean.page - 1}"/></c:url>
                    <a class="page-link" href="${pageUrl}">上一页</a>
                </li>
                <c:forEach begin="1" end="${pageBean.totalPages}" var="p">
                    <li class="page-item ${p == pageBean.page ? 'active' : ''}">
                        <c:url var="pageUrl" value="${listUrl}"><c:param name="page" value="${p}"/></c:url>
                        <a class="page-link" href="${pageUrl}">${p}</a>
                    </li>
                </c:forEach>
                <li class="page-item ${pageBean.page >= pageBean.totalPages ? 'disabled' : ''}">
                    <c:url var="pageUrl" value="${listUrl}"><c:param name="page" value="${pageBean.page + 1}"/></c:url>
                    <a class="page-link" href="${pageUrl}">下一页</a>
                </li>
            </ul>
        </nav>
    </c:if>
</div>
