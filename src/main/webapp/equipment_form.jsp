<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="${mode == 'edit' ? '编辑设备' : '新增设备'} - 高校实验室设备借用与报修管理系统"
       scope="request"/>
<%@ include file="/common/header.jsp" %>

<div class="row justify-content-center">
    <div class="col-lg-7">
        <div class="card p-4">
            <h4 class="fw-bold mb-1">${mode == 'edit' ? '编辑设备' : '新增设备'}</h4>
            <p class="text-muted small mb-4">
                <c:choose>
                    <c:when test="${mode == 'edit'}">修改设备基础信息，可用库存将按“总数量 - 已借出数量”自动重算</c:when>
                    <c:otherwise>新增设备的可用库存默认等于总数量，状态默认为“正常”</c:otherwise>
                </c:choose>
            </p>

            <form method="post" action="${pageContext.request.contextPath}/equipment?action=save">
                <c:if test="${mode == 'edit'}">
                    <input type="hidden" name="id" value="${equipment.id}">
                </c:if>

                <div class="mb-3">
                    <label class="form-label" for="name">设备名称</label>
                    <input type="text" class="form-control" id="name" name="name" required maxlength="60"
                           value="<c:out value='${equipment.name}'/>" placeholder="如：STM32F407 开发板套件">
                </div>

                <div class="row">
                    <div class="col-md-6 mb-3">
                        <label class="form-label" for="category">设备分类</label>
                        <select class="form-select" id="category" name="category" required>
                            <option value="开发板" ${equipment.category == '开发板' ? 'selected' : ''}>开发板</option>
                            <option value="仪器仪表" ${equipment.category == '仪器仪表' ? 'selected' : ''}>仪器仪表</option>
                            <option value="影音设备" ${equipment.category == '影音设备' ? 'selected' : ''}>影音设备</option>
                            <option value="其他" ${equipment.category == '其他' ? 'selected' : ''}>其他</option>
                        </select>
                    </div>

                    <div class="col-md-6 mb-3">
                        <label class="form-label" for="totalQty">设备总数量</label>
                        <input type="number" class="form-control" id="totalQty" name="totalQty"
                               required min="1" max="9999" value="${equipment.totalQty}">
                        <c:if test="${mode == 'edit'}">
                            <div class="form-text">
                                当前已借出 ${equipment.borrowedQty} 台，总数量不能小于该值
                            </div>
                        </c:if>
                    </div>
                </div>

                <div class="mb-4">
                    <label class="form-label" for="location">存放位置</label>
                    <input type="text" class="form-control" id="location" name="location" required maxlength="60"
                           value="<c:out value='${equipment.location}'/>" placeholder="如：实验楼 302 柜 A1">
                </div>

                <div class="d-flex gap-2">
                    <button type="submit" class="btn btn-primary px-4">保存</button>
                    <a class="btn btn-outline-secondary"
                       href="${pageContext.request.contextPath}/equipment?action=list">返回设备大厅</a>
                </div>
            </form>
        </div>
    </div>
</div>

</div><!-- 闭合 header.jsp 中打开的 .container -->
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
