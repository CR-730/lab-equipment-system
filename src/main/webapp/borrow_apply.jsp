<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="借用申请 - 高校实验室设备借用与报修管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<div class="row justify-content-center">
    <div class="col-lg-7">
        <div class="page-header">
            <div>
                <h4>设备借用申请</h4>
                <p class="page-sub">提交后进入待审批状态，管理员通过后即完成借出并扣减库存</p>
            </div>
        </div>

        <div class="card p-4">
            <form method="post" action="${pageContext.request.contextPath}/borrow?action=apply">
                <%-- 从设备大厅进入时 selectedEquipment 非空（设备已锁定），否则从下拉列表自选 --%>
                <c:choose>
                    <c:when test="${not empty selectedEquipment}">
                        <input type="hidden" name="equipmentId" value="${selectedEquipment.id}">
                        <div class="mb-3 p-3 rounded-3" style="background: var(--brand-soft);">
                            <div class="d-flex justify-content-between align-items-start">
                                <div>
                                    <div class="fw-semibold fs-5"><c:out value="${selectedEquipment.name}"/></div>
                                    <div class="small text-muted mt-1">
                                        <span class="chip"><c:out value="${selectedEquipment.category}"/></span>
                                        <c:out value="${selectedEquipment.location}"/>
                                    </div>
                                </div>
                                <span class="badge bg-success">可用 ${selectedEquipment.availableQty} / ${selectedEquipment.totalQty}</span>
                            </div>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="mb-3">
                            <label class="form-label" for="equipmentId">借用设备</label>
                            <select class="form-select" id="equipmentId" name="equipmentId" required>
                                <option value="">-- 请选择设备 --</option>
                                <c:forEach items="${equipmentList}" var="item">
                                    <option value="${item.id}">
                                        <c:out value="${item.name}"/>（${item.category} | 可用 ${item.availableQty} 台）
                                    </option>
                                </c:forEach>
                            </select>
                        </div>
                    </c:otherwise>
                </c:choose>

                <div class="row">
                    <div class="col-md-6 mb-3">
                        <label class="form-label" for="borrowQty">借用数量</label>
                        <input type="number" class="form-control" id="borrowQty" name="borrowQty"
                               min="1" max="${not empty selectedEquipment ? selectedEquipment.availableQty : 99}"
                               value="1" required>
                    </div>
                    <div class="col-md-6 mb-3">
                        <label class="form-label" for="expectedReturnDate">预计归还日期</label>
                        <input type="date" class="form-control" id="expectedReturnDate" name="expectedReturnDate"
                               min="${today}" required>
                    </div>
                </div>

                <div class="mb-4">
                    <label class="form-label" for="reason">借用理由 / 实验用途</label>
                    <textarea class="form-control" id="reason" name="reason" rows="3" maxlength="255" required
                              placeholder="请简述课程实验、科研项目或竞赛用途（不超过 255 字）"></textarea>
                </div>

                <div class="d-flex gap-2">
                    <button type="submit" class="btn btn-primary px-4">提交借用申请</button>
                    <a class="btn btn-outline-secondary"
                       href="${pageContext.request.contextPath}/borrow?action=myList">取消</a>
                </div>
            </form>
        </div>
    </div>
</div>

<%@ include file="/common/footer.jsp" %>
