<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="借用审批 - 高校实验室设备借用与报修管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<c:url var="listUrl" value="/borrow">
    <c:param name="action" value="adminList"/>
    <c:param name="status" value="${status}"/>
</c:url>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<!-- 实时统计看板：点击卡片即跳转到对应筛选 -->
<div class="row g-3 mb-4">
    <div class="col-6 col-lg-3">
        <a class="text-decoration-none" href="${ctx}/borrow?action=adminList&amp;status=PENDING">
            <div class="card stat-card p-3">
                <div class="small text-muted">待审批借用</div>
                <div class="fs-3 fw-bold text-warning">${stats.pendingCount}</div>
            </div>
        </a>
    </div>
    <div class="col-6 col-lg-3">
        <a class="text-decoration-none" href="${ctx}/borrow?action=adminList&amp;status=BORROWED">
            <div class="card stat-card p-3">
                <div class="small text-muted">当前借出中</div>
                <div class="fs-3 fw-bold text-primary">${stats.borrowedCount}</div>
            </div>
        </a>
    </div>
    <div class="col-6 col-lg-3">
        <a class="text-decoration-none" href="${ctx}/borrow?action=adminList&amp;status=BORROWED">
            <div class="card stat-card p-3 ${stats.overdueCount gt 0 ? 'border-danger' : ''}">
                <div class="small text-muted">逾期未还</div>
                <div class="fs-3 fw-bold ${stats.overdueCount gt 0 ? 'text-danger' : ''}">${stats.overdueCount}</div>
            </div>
        </a>
    </div>
    <div class="col-6 col-lg-3">
        <a class="text-decoration-none" href="${ctx}/repair?action=list&amp;status=PENDING">
            <div class="card stat-card p-3">
                <div class="small text-muted">维修中设备</div>
                <div class="fs-3 fw-bold text-secondary">${stats.repairingCount}</div>
            </div>
        </a>
    </div>
</div>

<div class="page-header">
    <div>
        <h4>借用审批与归还管理</h4>
        <p class="page-sub">审批通过自动扣减库存，确认归还自动恢复库存</p>
    </div>
</div>

<!-- 状态筛选 -->
<div class="filter-chips mb-3">
    <a class="btn ${empty status ? 'btn-primary' : 'btn-outline-secondary'}"
       href="${ctx}/borrow?action=adminList">全部</a>
    <a class="btn ${status == 'PENDING' ? 'btn-primary' : 'btn-outline-secondary'}"
       href="${ctx}/borrow?action=adminList&amp;status=PENDING">待审批</a>
    <a class="btn ${status == 'BORROWED' ? 'btn-primary' : 'btn-outline-secondary'}"
       href="${ctx}/borrow?action=adminList&amp;status=BORROWED">已借出</a>
    <a class="btn ${status == 'REJECTED' ? 'btn-primary' : 'btn-outline-secondary'}"
       href="${ctx}/borrow?action=adminList&amp;status=REJECTED">已驳回</a>
    <a class="btn ${status == 'RETURNED' ? 'btn-primary' : 'btn-outline-secondary'}"
       href="${ctx}/borrow?action=adminList&amp;status=RETURNED">已归还</a>
    <a class="btn ${status == 'CANCELLED' ? 'btn-primary' : 'btn-outline-secondary'}"
       href="${ctx}/borrow?action=adminList&amp;status=CANCELLED">已取消</a>
</div>

<div class="card">
    <div class="table-responsive">
        <table class="table table-hover align-middle mb-0">
            <thead>
            <tr>
                <th>借用人</th>
                <th>设备名称</th>
                <th class="text-center">数量</th>
                <th>借用理由</th>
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
                        <div class="cell-main"><c:out value="${r.userRealName}"/></div>
                        <div class="cell-sub"><c:out value="${r.username}"/></div>
                    </td>
                    <td>
                        <div class="cell-main"><c:out value="${r.equipmentName}"/></div>
                        <div class="cell-sub"><c:out value="${r.equipmentLocation}"/></div>
                    </td>
                    <td class="text-center">${r.borrowQty}</td>
                    <td class="small cell-wrap"><c:out value="${r.reason}"/></td>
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
                            <form class="d-inline" method="post" action="${ctx}/borrow?action=approve"
                                  onsubmit="return confirm('确认通过该借用申请并扣减库存吗？');">
                                <input type="hidden" name="id" value="${r.id}">
                                <input type="hidden" name="status" value="${status}">
                                <input type="hidden" name="page" value="${pageBean.page}">
                                <button type="submit" class="btn btn-sm btn-success">通过</button>
                            </form>
                            <button type="button" class="btn btn-sm btn-outline-danger"
                                    data-id="${r.id}" data-info="<c:out value='${r.userRealName} - ${r.equipmentName}'/>"
                                    onclick="openRejectModal(this)">驳回</button>
                        </c:if>
                        <c:if test="${r.status == 'BORROWED'}">
                            <form class="d-inline" method="post" action="${ctx}/borrow?action=returnEq"
                                  onsubmit="return confirm('确认设备已归还并恢复库存吗？');">
                                <input type="hidden" name="id" value="${r.id}">
                                <input type="hidden" name="status" value="${status}">
                                <input type="hidden" name="page" value="${pageBean.page}">
                                <button type="submit" class="btn btn-sm btn-primary">确认归还</button>
                            </form>
                        </c:if>
                        <c:if test="${r.status != 'PENDING' and r.status != 'BORROWED'}">
                            <span class="text-muted">-</span>
                        </c:if>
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

<!-- 驳回理由弹窗 -->
<div class="modal fade" id="rejectModal" tabindex="-1">
    <div class="modal-dialog">
        <form class="modal-content" method="post" action="${ctx}/borrow?action=reject">
            <input type="hidden" name="id" id="rejectRecordId">
            <input type="hidden" name="status" value="${status}">
            <input type="hidden" name="page" value="${pageBean.page}">

            <div class="modal-header">
                <h5 class="modal-title">驳回借用申请</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <div class="small text-muted mb-2" id="rejectTargetInfo"></div>
                <label class="form-label" for="rejectReason">驳回理由 <span class="text-danger">*</span></label>
                <textarea class="form-control" id="rejectReason" name="rejectReason" rows="3" maxlength="255"
                          placeholder="学生可在“我的借用”中查看该理由" required></textarea>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-light" data-bs-dismiss="modal">取消</button>
                <button type="submit" class="btn btn-danger">确认驳回</button>
            </div>
        </form>
    </div>
</div>

<script>
    function openRejectModal(btn) {
        document.getElementById('rejectRecordId').value = btn.dataset.id;
        document.getElementById('rejectTargetInfo').textContent = '申请对象：' + btn.dataset.info;
        document.getElementById('rejectReason').value = '';
        new bootstrap.Modal(document.getElementById('rejectModal')).show();
    }
</script>
<%@ include file="/common/footer.jsp" %>
