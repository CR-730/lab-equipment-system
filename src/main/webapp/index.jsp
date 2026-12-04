<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="首页 - 高校实验室设备管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<div class="card p-4 p-md-5">
    <div class="row align-items-center">
        <div class="col-lg-8">
            <h2 class="fw-bold mb-3">高校实验室设备借用与报修管理系统</h2>
            <p class="text-muted mb-4">
                面向实验室仪器设备全生命周期管理，提供设备台账检索、学生在线借用申请、管理员审批与归还入库、
                以及设备故障报修联动锁定功能，保障实验室资产账实相符、安全高效流转。
            </p>

            <div class="d-flex flex-wrap gap-2">
                <c:choose>
                    <c:when test="${not empty sessionScope.loginUser}">
                        <a href="${pageContext.request.contextPath}/equipment?action=list" class="btn btn-primary px-4">
                            进入设备大厅
                        </a>
                        <c:if test="${sessionScope.loginUser.role == 'STUDENT'}">
                            <a href="${pageContext.request.contextPath}/borrow?action=myList" class="btn btn-outline-primary px-4">
                                查看我的借用
                            </a>
                        </c:if>
                        <c:if test="${sessionScope.loginUser.role == 'ADMIN'}">
                            <a href="${pageContext.request.contextPath}/borrow?action=adminList" class="btn btn-outline-primary px-4">
                                进入审批看板
                            </a>
                        </c:if>
                    </c:when>
                    <c:otherwise>
                        <a href="${pageContext.request.contextPath}/login.jsp" class="btn btn-primary px-4">
                            立即登录
                        </a>
                        <a href="${pageContext.request.contextPath}/register.jsp" class="btn btn-outline-secondary px-4">
                            学生注册
                        </a>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>

        <div class="col-lg-4 mt-4 mt-lg-0">
            <div class="bg-light rounded-3 p-3">
                <h6 class="fw-semibold mb-2">核心业务闭环</h6>
                <ol class="small text-muted mb-0 ps-3">
                    <li class="mb-1">管理员维护设备台账与库存</li>
                    <li class="mb-1">学生检索设备并在线提交借用</li>
                    <li class="mb-1">管理员审批扣库存 / 归还恢复库存</li>
                    <li>故障报修自动锁定，修复后恢复可借</li>
                </ol>
            </div>
        </div>
    </div>
</div>

</div><!-- 闭合 header.jsp 中打开的 .container -->
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
