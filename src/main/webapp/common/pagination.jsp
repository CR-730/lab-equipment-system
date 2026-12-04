<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%-- 通用真分页导航：调用方需先准备 listUrl（c:url 生成、已含上下文路径与筛选条件）与 pageBean。
     这里只追加 page 参数，不能再套 c:url，否则上下文路径会被重复 prepend --%>
<c:set var="pageSep" value="${fn:contains(listUrl, '?') ? '&' : '?'}"/>
<div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mt-3">
    <span class="small text-muted">共 ${pageBean.total} 条记录，第 ${pageBean.page} / ${pageBean.totalPages} 页</span>
    <c:if test="${pageBean.totalPages gt 1}">
        <nav aria-label="分页导航">
            <ul class="pagination pagination-sm mb-0">
                <li class="page-item ${pageBean.page <= 1 ? 'disabled' : ''}">
                    <a class="page-link" href="${listUrl}${pageSep}page=${pageBean.page - 1}">上一页</a>
                </li>
                <c:forEach begin="1" end="${pageBean.totalPages}" var="p">
                    <li class="page-item ${p == pageBean.page ? 'active' : ''}">
                        <a class="page-link" href="${listUrl}${pageSep}page=${p}">${p}</a>
                    </li>
                </c:forEach>
                <li class="page-item ${pageBean.page >= pageBean.totalPages ? 'disabled' : ''}">
                    <a class="page-link" href="${listUrl}${pageSep}page=${pageBean.page + 1}">下一页</a>
                </li>
            </ul>
        </nav>
    </c:if>
</div>
