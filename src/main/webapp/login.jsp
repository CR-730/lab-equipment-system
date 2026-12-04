<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="登录 - 高校实验室设备借用与报修管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<div class="row justify-content-center">
    <div class="col-md-5">
        <div class="card p-4">
            <h4 class="fw-bold mb-1">用户登录</h4>
            <p class="text-muted small mb-4">请使用学号或管理员账号登录系统</p>

            <c:if test="${not empty param.msg}">
                <div class="alert alert-success"><c:out value="${param.msg}"/></div>
            </c:if>
            <c:if test="${not empty sessionScope.flashError}">
                <div class="alert alert-warning"><c:out value="${sessionScope.flashError}"/></div>
                <c:remove var="flashError" scope="session"/>
            </c:if>

            <form method="post" action="${pageContext.request.contextPath}/user?action=login">
                <div class="mb-3">
                    <label class="form-label" for="username">账号 / 学号</label>
                    <input type="text" class="form-control" id="username" name="username" required maxlength="30"
                           value="<c:out value='${empty username ? param.username : username}'/>"
                           placeholder="如：admin 或 20230001">
                </div>
                <div class="mb-3">
                    <label class="form-label" for="password">密码</label>
                    <input type="password" class="form-control" id="password" name="password"
                           required maxlength="64" placeholder="请输入密码">
                </div>
                <button type="submit" class="btn btn-primary w-100">登 录</button>
            </form>

            <div class="text-center mt-3 small">
                还没有账号？<a href="${pageContext.request.contextPath}/register.jsp">学生注册</a>
            </div>
            <hr class="my-3">
            <div class="small text-muted">
                测试账号：管理员 <code>admin / 123456</code>；学生 <code>20230001 / 123456</code>
            </div>
        </div>
    </div>
</div>

</div><!-- 闭合 header.jsp 中打开的 .container -->
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
