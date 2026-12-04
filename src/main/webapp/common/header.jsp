<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
  公共页面头部与导航栏母版（公共底座）
  使用方式：在各业务 JSP 页面顶部（无需重复手写 <html>/<head>/<body>）通过 <%@ include file="/common/header.jsp" %> 引入，
           并在业务页面末尾闭合 </div>、</body>、</html> 及引入 Bootstrap JS。
  约定：登录用户信息统一存放在 Session 键 loginUser 中，包含 realName、role 字段。
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>${empty pageTitle ? '高校实验室设备借用与报修管理系统' : pageTitle}</title>
    <!-- 引入 Bootstrap 5 CSS -->
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <!-- 引入项目自定义样式 -->
    <link href="${pageContext.request.contextPath}/static/css/style.css" rel="stylesheet">
</head>
<body>

<nav class="navbar navbar-expand-lg navbar-dark bg-primary shadow-sm mb-4">
    <div class="container">
        <a class="navbar-brand" href="${pageContext.request.contextPath}/index.jsp">
            高校实验室设备管理系统
        </a>
        <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#mainNavbar">
            <span class="navbar-toggler-icon"></span>
        </button>

        <div class="collapse navbar-collapse" id="mainNavbar">
            <!-- 左侧功能菜单：根据 Session 中的用户角色动态渲染 -->
            <ul class="navbar-nav me-auto">
                <c:if test="${not empty sessionScope.loginUser}">
                    <li class="nav-item">
                        <a class="nav-link" href="${pageContext.request.contextPath}/equipment?action=list">设备大厅</a>
                    </li>

                    <!-- 学生端专属菜单 -->
                    <c:if test="${sessionScope.loginUser.role == 'STUDENT'}">
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/borrow?action=myList">我的借用</a>
                        </li>
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/repair?action=list">故障报修</a>
                        </li>
                    </c:if>

                    <!-- 管理员端专属菜单 -->
                    <c:if test="${sessionScope.loginUser.role == 'ADMIN'}">
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/borrow?action=adminList">借用审批看板</a>
                        </li>
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/repair?action=list">故障报修处理</a>
                        </li>
                    </c:if>
                </c:if>
            </ul>

            <!-- 右侧登录状态区域 -->
            <ul class="navbar-nav">
                <c:choose>
                    <c:when test="${not empty sessionScope.loginUser}">
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/profile.jsp">
                                ${sessionScope.loginUser.realName}
                                <span class="badge bg-light text-primary ms-1">
                                    ${sessionScope.loginUser.role == 'ADMIN' ? '管理员' : '学生'}
                                </span>
                            </a>
                        </li>
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/user?action=logout">退出</a>
                        </li>
                    </c:when>
                    <c:otherwise>
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/login.jsp">登录</a>
                        </li>
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/register.jsp">注册</a>
                        </li>
                    </c:otherwise>
                </c:choose>
            </ul>
        </div>
    </div>
</nav>

<div class="container pb-5">
    <!-- 统一消息提示条：由 Servlet 通过 request.setAttribute("msg"/"error", ...) 传入 -->
    <c:if test="${not empty requestScope.msg}">
        <div class="alert alert-success alert-dismissible fade show" role="alert">
            ${requestScope.msg}
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
    </c:if>
    <c:if test="${not empty requestScope.error}">
        <div class="alert alert-danger alert-dismissible fade show" role="alert">
            ${requestScope.error}
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
    </c:if>
