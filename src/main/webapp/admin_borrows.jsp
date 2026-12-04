<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="借用审批与状态看板 - 高校实验室设备管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<!-- 顶部 4 张实时状态统计看板卡片 -->
<div class="row g-3 mb-4">
    <div class="col-6 col-md-3">
        <a href="${pageContext.request.contextPath}/borrow?action=adminList&status=PENDING" class="text-decoration-none">
            <div class="card stat-card p-3 border-start border-warning border-4">
                <div class="small text-muted">待审批借用数</div>
                <div class="fs-3 fw-bold text-warning mt-1">${stats.pendingCount}</div>
            </div>
        </a>
    </div>
    <div class="col-6 col-md-3">
        <a href="${pageContext.request.contextPath}/borrow?action=adminList&status=BORROWED" class="text-decoration-none">
            <div class="card stat-card p-3 border-start border-primary border-4">
                <div class="small text-muted">当前借出中</div>
                <div class="fs-3 fw-bold text-primary mt-1">${stats.borrowedCount}</div>
            </div>
        </a>
    </div>
    <div class="col-6 col-md-3">
        <a href="${pageContext.request.contextPath}/borrow?action=adminList&status=BORROWED" class="text-decoration-none">
            <div class="card stat-card p-3 border-start border-4 ${stats.overdueCount > 0 ? 'border-danger bg-danger bg-opacity-10' : 'border-secondary'}">
                <div class="small ${stats.overdueCount > 0 ? 'text-danger fw-semibold' : 'text-muted'}">逾期未还提醒</div>
                <div class="fs-3 fw-bold ${stats.overdueCount > 0 ? 'text-danger' : 'text-secondary'} mt-1">${stats.overdueCount}</div>
            </div>
        </a>
    </div>
    <div class="col-6 col-md-3">
        <a href="${pageContext.request.contextPath}/repair?action=list&status=PENDING" class="text-decoration-none">
            <div class="card stat-card p-3 border-start border-info border-4">
                <div class="small text-muted">维修中设备数</div>
                <div class="fs-3 fw-bold text-info mt-1">${stats.repairingCount}</div>
            </div>
        </a>
    </div>
</div>

<!-- 借用审批与归还管理列表 -->
<div class="card p-4">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <h4 class="fw-bold mb-0">借用审批与归还管理</h4>
        <div class="d-flex flex-wrap gap-2">
            <a href="${pageContext.request.contextPath}/borrow?action=adminList"
               class="btn btn-sm ${empty status ? 'btn-primary' : 'btn-outline-secondary'}">全部</a>
            <a href="${pageContext.request.contextPath}/borrow?action=adminList&status=PENDING"
               class="btn btn-sm ${status == 'PENDING' ? 'btn-primary' : 'btn-outline-secondary'}">待审批</a>
            <a href="${pageContext.request.contextPath}/borrow?action=adminList&status=BORROWED"
               class="btn btn-sm ${status == 'BORROWED' ? 'btn-primary' : 'btn-outline-secondary'}">已借出</a>
            <a href="${pageContext.request.contextPath}/borrow?action=adminList&status=REJECTED"
               class="btn btn-sm ${status == 'REJECTED' ? 'btn-primary' : 'btn-outline-secondary'}">已驳回</a>
            <a href="${pageContext.request.contextPath}/borrow?action=adminList&status=RETURNED"
               class="btn btn-sm ${status == 'RETURNED' ? 'btn-primary' : 'btn-outline-secondary'}">已归还</a>
            <a href="${pageContext.request.contextPath}/borrow?action=adminList&status=CANCELLED"
               class="btn btn-sm ${status == 'CANCELLED' ? 'btn-primary' : 'btn-outline-secondary'}">已取消</a>
        </div>
    </div>

    <div class="table-responsive">
        <table class="table table-hover align-middle">
            <thead>
            <tr>
                <th>借用人</th>
                <th>设备名称</th>
                <th>数量</th>
                <th>借用理由</th>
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
                        <div class="fw-semibold">${r.userRealName}</div>
                        <div class="small text-muted">${r.username}</div>
                    </td>
                    <td>
                        <div class="fw-semibold">${r.equipmentName}</div>
                        <div class="small text-muted">${r.equipmentLocation}</div>
                    </td>
                    <td>${r.borrowQty}</td>
                    <td class="small" style="max-width: 200px;">${r.reason}</td>
                    <td class="small">${r.expectedReturnDate}</td>
                    <td class="small text-muted">
                        <c:out value="${r.actualReturnDate}" default="-"/>
                    </td>
                    <td>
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
                    <td class="small text-danger" style="max-width: 160px;">
                        <c:out value="${r.rejectReason}" default="-"/>
                    </td>
                    <td style="white-space: nowrap;">
                        <c:if test="${r.status == 'PENDING'}">
                            <form action="${pageContext.request.contextPath}/borrow" method="post" class="d-inline"
                                  onsubmit="return confirm('确认通过该借用申请并扣减库存吗？');">
                                <input type="hidden" name="action" value="approve">
                                <input type="hidden" name="id" value="${r.id}">
                                <input type="hidden" name="status" value="${status}">
                                <input type="hidden" name="page" value="${page}">
                                <button type="submit" class="btn btn-success btn-sm">通过</button>
                            </form>
                            <button type="button" class="btn btn-outline-danger btn-sm"
                                    data-id="${r.id}"
                                    data-info="<c:out value='${r.userRealName} - ${r.equipmentName}'/>"
                                    onclick="openRejectModal(this)">
                                驳回
                            </button>
                        </c:if>
                        <c:if test="${r.status == 'BORROWED'}">
                            <form action="${pageContext.request.contextPath}/borrow" method="post" class="d-inline"
                                  onsubmit="return confirm('确认设备已归还并恢复库存吗？');">
                                <input type="hidden" name="action" value="returnEq">
                                <input type="hidden" name="id" value="${r.id}">
                                <input type="hidden" name="status" value="${status}">
                                <input type="hidden" name="page" value="${page}">
                                <button type="submit" class="btn btn-primary btn-sm">确认归还</button>
                            </form>
                        </c:if>
                        <c:if test="${r.status != 'PENDING' && r.status != 'BORROWED'}">
                            <span class="text-muted small">-</span>
                        </c:if>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>

    <!-- 真分页导航 -->
    <div class="d-flex justify-content-between align-items-center mt-3">
        <div class="small text-muted">共 ${totalCount} 条记录，第 ${page} / ${totalPages} 页</div>
        <nav>
            <ul class="pagination pagination-sm mb-0">
                <li class="page-item ${page <= 1 ? 'disabled' : ''}">
                    <a class="page-link"
                       href="${pageContext.request.contextPath}/borrow?action=adminList&status=${status}&page=${page - 1}">上一页</a>
                </li>
                <c:forEach begin="1" end="${totalPages}" var="p">
                    <li class="page-item ${p == page ? 'active' : ''}">
                        <a class="page-link"
                           href="${pageContext.request.contextPath}/borrow?action=adminList&status=${status}&page=${p}">${p}</a>
                    </li>
                </c:forEach>
                <li class="page-item ${page >= totalPages ? 'disabled' : ''}">
                    <a class="page-link"
                       href="${pageContext.request.contextPath}/borrow?action=adminList&status=${status}&page=${page + 1}">下一页</a>
                </li>
            </ul>
        </nav>
    </div>
</div>

<!-- 驳回理由填写弹窗 -->
<div class="modal fade" id="rejectModal" tabindex="-1">
    <div class="modal-dialog">
        <form action="${pageContext.request.contextPath}/borrow" method="post" class="modal-content">
            <input type="hidden" name="action" value="reject">
            <input type="hidden" id="rejectRecordId" name="id">
            <input type="hidden" name="status" value="${status}">
            <input type="hidden" name="page" value="${page}">

            <div class="modal-header">
                <h5 class="modal-title fw-bold">驳回借用申请</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <div class="small text-muted mb-2" id="rejectTargetInfo"></div>
                <label for="rejectReason" class="form-label fw-semibold">驳回理由 <span class="text-danger">*</span></label>
                <textarea id="rejectReason" name="rejectReason" class="form-control" rows="3" maxlength="255"
                          placeholder="请输入驳回原因，学生可在个人借用记录中查看" required></textarea>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-light" data-bs-dismiss="modal">取消</button>
                <button type="submit" class="btn btn-danger">确认驳回</button>
            </div>
        </form>
    </div>
</div>

</div><!-- 闭合 header.jsp 中打开的 .container -->
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script>
    function openRejectModal(btn) {
        document.getElementById('rejectRecordId').value = btn.dataset.id;
        document.getElementById('rejectTargetInfo').textContent = '申请对象：' + btn.dataset.info;
        document.getElementById('rejectReason').value = '';
        new bootstrap.Modal(document.getElementById('rejectModal')).show();
    }
</script>
</body>
</html>
