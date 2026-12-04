<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
  登录 / 注册页公共头部（不带导航栏）：整屏素描背景 + 右侧磨砂登录框，
  表单内容由 login.jsp / register.jsp 自己填写，
  末尾用 /common/footer_auth.jsp 闭合。使用前同样需先设置 pageTitle。
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>${empty pageTitle ? '高校实验室设备借用与报修管理系统' : pageTitle}</title>
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <link href="${ctx}/static/vendor/bootstrap/css/bootstrap.min.css" rel="stylesheet">
    <link href="${ctx}/static/vendor/bootstrap-icons/bootstrap-icons.min.css" rel="stylesheet">
    <link href="${ctx}/static/vendor/outfit/latin-500.css" rel="stylesheet">
    <link href="${ctx}/static/vendor/outfit/latin-700.css" rel="stylesheet">
    <link href="${ctx}/static/vendor/outfit/latin-800.css" rel="stylesheet">
    <link href="${ctx}/static/css/style.css" rel="stylesheet">
</head>
<body class="auth-body">

<div class="auth-screen">
    <!-- 整屏素描背景（替换 static/img/login-sketch.jpg）+ 纸色遮罩 -->
    <div class="auth-bg" aria-hidden="true"></div>
    <div class="auth-scrim" aria-hidden="true"></div>

    <!-- 左下：中英文项目文案 -->
    <div class="auth-copy">
        <span class="auth-tag"><i class="bi bi-cpu"></i>Smart Lab</span>
        <h1 class="auth-title">实验室设备<br>借用与报修管理系统</h1>
        <p class="auth-en">Laboratory Equipment<br>Borrow &amp; Repair System</p>
        <ul class="auth-points">
            <li><i class="bi bi-search"></i>设备台账一站式检索</li>
            <li><i class="bi bi-arrow-repeat"></i>在线借用、审批归还闭环</li>
            <li><i class="bi bi-shield-check"></i>故障报修自动锁定联动</li>
        </ul>
    </div>

    <!-- 右侧空白处：磨砂登录框 -->
    <div class="auth-panel">
        <div class="auth-form">

        <!-- 窄屏时显示的品牌头（宽屏由左侧插画承担） -->
        <div class="auth-brand">
            <span class="brand-mark"><i class="bi bi-cpu"></i></span>高校实验室设备管理系统
        </div>

        <!-- 统一消息提示条：错误优先于成功 -->
        <c:if test="${not empty requestScope.error or not empty sessionScope.flashError}">
            <div class="alert alert-danger" role="alert">
                <i class="bi bi-exclamation-circle me-2"></i>
                <c:out value="${not empty requestScope.error ? requestScope.error : sessionScope.flashError}"/>
            </div>
            <c:remove var="flashError" scope="session"/>
        </c:if>
        <c:if test="${not empty sessionScope.flashMsg}">
            <div class="alert alert-success" role="alert">
                <i class="bi bi-check-circle me-2"></i>
                <c:out value="${sessionScope.flashMsg}"/>
            </div>
            <c:remove var="flashMsg" scope="session"/>
        </c:if>
