<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="首页 - 高校实验室设备借用与报修管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<div class="card p-4 p-md-5">
    <div class="row align-items-center g-4">
        <div class="col-lg-8">
            <h2 class="fw-bold mb-3">高校实验室设备借用与报修管理系统</h2>
            <p class="text-muted mb-4">
                面向实验室仪器设备的借用与报修全流程管理：学生在线申请借用、管理员审批与归还入库、
                设备故障报修自动锁定、修复后恢复可借，保障实验室资产账实相符、安全高效流转。
            </p>
            <div class="d-flex flex-wrap gap-2">
                <c:choose>
                    <c:when test="${sessionScope.loginUser.role == 'STUDENT'}">
                        <a class="btn btn-primary px-4" href="${pageContext.request.contextPath}/equipment?action=list">
                            进入设备大厅
                        </a>
                        <a class="btn btn-outline-primary px-4" href="${pageContext.request.contextPath}/borrow?action=myList">
                            查看我的借用
                        </a>
                    </c:when>
                    <c:when test="${sessionScope.loginUser.role == 'ADMIN'}">
                        <a class="btn btn-primary px-4" href="${pageContext.request.contextPath}/borrow?action=adminList">
                            进入审批看板
                        </a>
                        <a class="btn btn-outline-primary px-4" href="${pageContext.request.contextPath}/equipment?action=list">
                            设备台账管理
                        </a>
                    </c:when>
                    <c:otherwise>
                        <a class="btn btn-primary px-4" href="${pageContext.request.contextPath}/login.jsp">立即登录</a>
                        <a class="btn btn-outline-secondary px-4" href="${pageContext.request.contextPath}/register.jsp">学生注册</a>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>

        <div class="col-lg-4">
            <div class="p-3 rounded-3" style="background: var(--brand-soft);">
                <h6 class="fw-bold mb-3">核心业务闭环</h6>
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

<%@ include file="/common/footer.jsp" %>
