<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="登录 - 高校实验室设备借用与报修管理系统" scope="request"/>
<%@ include file="/common/auth_top.jsp" %>

<h2>欢迎回来</h2>
<p class="auth-lead">请登录你的账号，开始管理实验室设备</p>

<form method="post" action="${pageContext.request.contextPath}/user?action=login">
    <div class="mb-3">
        <label class="form-label" for="username">账号 / 学号</label>
        <div class="input-group">
            <span class="input-group-text"><i class="bi bi-person"></i></span>
            <input type="text" class="form-control" id="username" name="username" required maxlength="30"
                   value="<c:out value='${empty username ? param.username : username}'/>"
                   placeholder="如：admin 或 20230001">
        </div>
    </div>

    <div class="mb-3">
        <label class="form-label" for="password">密码</label>
        <div class="input-group">
            <span class="input-group-text"><i class="bi bi-lock"></i></span>
            <input type="password" class="form-control" id="password" name="password"
                   required maxlength="64" placeholder="请输入密码">
        </div>
    </div>

    <div class="form-check mb-4">
        <input class="form-check-input" type="checkbox" id="rememberMe" name="rememberMe" value="on">
        <label class="form-check-label" for="rememberMe">7 天内记住登录，下次访问免输密码</label>
    </div>

    <button type="submit" class="btn btn-primary btn-lg w-100 auth-submit">登 录</button>
</form>

<div class="auth-switch">
    还没有账号？<a href="${pageContext.request.contextPath}/register.jsp">学生注册</a>
</div>
<p class="auth-demo">演示账号：管理员 <code>admin / 123456</code>，学生 <code>20230001 / 123456</code></p>

<%@ include file="/common/footer_auth.jsp" %>
