<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="发起借用申请 - 高校实验室设备管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<div class="row justify-content-center">
    <div class="col-lg-7">
        <div class="card p-4">
            <div class="d-flex justify-content-between align-items-center mb-3">
                <h4 class="fw-bold mb-0">设备借用申请</h4>
                <a href="${pageContext.request.contextPath}/borrow?action=myList" class="btn btn-outline-secondary btn-sm">
                    返回我的借用
                </a>
            </div>

            <form action="${pageContext.request.contextPath}/borrow" method="post">
                <input type="hidden" name="action" value="apply">

                <c:choose>
                    <c:when test="${not empty selectedEquipment}">
                        <input type="hidden" name="equipmentId" value="${selectedEquipment.id}">
                        <div class="bg-light rounded-3 p-3 mb-3">
                            <div class="d-flex justify-content-between align-items-start">
                                <div>
                                    <div class="fw-semibold fs-5">${selectedEquipment.name}</div>
                                    <div class="small text-muted mt-1">
                                        分类：${selectedEquipment.category} | 存放位置：${selectedEquipment.location}
                                    </div>
                                </div>
                                <span class="badge ${selectedEquipment.status == 'NORMAL' ? 'bg-success' : 'bg-warning text-dark'}">
                                    可用 ${selectedEquipment.availableQty} / ${selectedEquipment.totalQty} 台
                                </span>
                            </div>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="mb-3">
                            <label for="equipmentId" class="form-label fw-semibold">选择借用设备 <span class="text-danger">*</span></label>
                            <select id="equipmentId" name="equipmentId" class="form-select" required>
                                <option value="">-- 请选择正常可借设备 --</option>
                                <c:forEach items="${equipmentList}" var="item">
                                    <option value="${item.id}">
                                        ${item.name}（${item.category} | ${item.location} | 可用 ${item.availableQty} 台）
                                    </option>
                                </c:forEach>
                            </select>
                        </div>
                    </c:otherwise>
                </c:choose>

                <div class="row">
                    <div class="col-md-6 mb-3">
                        <label for="borrowQty" class="form-label fw-semibold">借用数量 <span class="text-danger">*</span></label>
                        <input type="number" id="borrowQty" name="borrowQty" class="form-control"
                               min="1" max="${not empty selectedEquipment ? selectedEquipment.availableQty : 99}"
                               value="1" required>
                    </div>
                    <div class="col-md-6 mb-3">
                        <label for="expectedReturnDate" class="form-label fw-semibold">预计归还日期 <span class="text-danger">*</span></label>
                        <input type="date" id="expectedReturnDate" name="expectedReturnDate" class="form-control"
                               min="${today}" required>
                    </div>
                </div>

                <div class="mb-4">
                    <label for="reason" class="form-label fw-semibold">借用理由 / 实验用途 <span class="text-danger">*</span></label>
                    <textarea id="reason" name="reason" class="form-control" rows="3" maxlength="255"
                              placeholder="请简述课程实验、科研项目或竞赛用途（不超过255字）" required></textarea>
                </div>

                <div class="d-flex gap-2">
                    <button type="submit" class="btn btn-primary px-4">提交借用申请</button>
                    <a href="${pageContext.request.contextPath}/borrow?action=myList" class="btn btn-light px-4">取消</a>
                </div>
            </form>
        </div>
    </div>
</div>

</div><!-- 闭合 header.jsp 中打开的 .container -->
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
