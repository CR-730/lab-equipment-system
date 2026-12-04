<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="学生注册 - 高校实验室设备借用与报修管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<div class="row justify-content-center">
    <div class="col-md-6">
        <div class="card p-4">
            <h4 class="fw-bold mb-1">学生注册</h4>
            <p class="text-muted small mb-4">注册后默认拥有学生角色，可浏览设备并提交借用/报修申请</p>

            <form method="post" action="${pageContext.request.contextPath}/user?action=register" id="registerForm">
                <div class="mb-3">
                    <label class="form-label" for="username">学号 / 账号</label>
                    <input type="text" class="form-control" id="username" name="username" required maxlength="30"
                           value="<c:out value='${username}'/>" placeholder="请输入学号，如 20230003">
                </div>
                <div class="mb-3">
                    <label class="form-label" for="realName">真实姓名</label>
                    <input type="text" class="form-control" id="realName" name="realName" required maxlength="30"
                           value="<c:out value='${realName}'/>" placeholder="请输入真实姓名">
                </div>
                <div class="mb-3">
                    <label class="form-label" for="password">密码</label>
                    <input type="password" class="form-control" id="password" name="password"
                           required maxlength="64" placeholder="请输入密码">
                </div>
                <div class="mb-3">
                    <label class="form-label" for="confirmPassword">确认密码</label>
                    <input type="password" class="form-control" id="confirmPassword" name="confirmPassword"
                           required maxlength="64" placeholder="请再次输入密码">
                </div>
                <button type="submit" class="btn btn-primary w-100">注 册</button>
            </form>

            <div class="text-center mt-3 small">
                已有账号？<a href="${pageContext.request.contextPath}/login.jsp">返回登录</a>
            </div>
        </div>
    </div>
</div>

</div><!-- 闭合 header.jsp 中打开的 .container -->
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script>
    // 前端双重校验：两次输入的密码必须一致（后端 Service 仍会再次校验）
    document.getElementById('registerForm').addEventListener('submit', function (event) {
        var password = document.getElementById('password').value;
        var confirmPassword = document.getElementById('confirmPassword').value;
        if (password !== confirmPassword) {
            event.preventDefault();
            alert('两次输入的密码不一致，请重新输入');
        }
    });
</script>
</body>
</html>
