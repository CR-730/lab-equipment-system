<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
  公共页面头部与导航栏母版
  使用方式：各业务 JSP 顶部 <%@ include file="/common/header.jsp" %>，末尾 <%@ include file="/common/footer.jsp" %> 闭合页面。
  约定：
  1. 登录用户存放在 Session 键 loginUser 中（User 对象，含 id、username、realName、role 字段）；
  2. 页面需先在 request 中设置 pageTitle 作为标题；
  3. 一次性提示统一由本文件展示：request 的 error（转发回显）或 Session 的 flashMsg / flashError（重定向前写入）。
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>${empty pageTitle ? '高校实验室设备借用与报修管理系统' : pageTitle}</title>
    <%-- 第三方库（Bootstrap / 图标 / Outfit 字体）全部放在项目 static/vendor 下，不依赖外网 CDN --%>
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <link href="${ctx}/static/vendor/bootstrap/css/bootstrap.min.css" rel="stylesheet">
    <link href="${ctx}/static/vendor/bootstrap-icons/bootstrap-icons.min.css" rel="stylesheet">
    <link href="${ctx}/static/vendor/outfit/latin-500.css" rel="stylesheet">
    <link href="${ctx}/static/vendor/outfit/latin-700.css" rel="stylesheet">
    <link href="${ctx}/static/vendor/outfit/latin-800.css" rel="stylesheet">
    <link href="${ctx}/static/css/style.css" rel="stylesheet">
</head>
<body>

<nav class="navbar navbar-expand-lg navbar-light sticky-top">
    <div class="container">
        <a class="navbar-brand" href="${pageContext.request.contextPath}/equipment?action=list">
            <span class="brand-mark"><i class="bi bi-cpu"></i></span>
            高校实验室设备管理系统
        </a>
        <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#mainNavbar">
            <span class="navbar-toggler-icon"></span>
        </button>

        <div class="collapse navbar-collapse" id="mainNavbar">
            <!-- 左侧功能菜单：按角色显示，学生与管理员各自只看到自己的入口 -->
            <ul class="navbar-nav me-auto">
                <c:if test="${not empty sessionScope.loginUser}">
                    <li class="nav-item">
                        <a class="nav-link" href="${pageContext.request.contextPath}/equipment?action=list">
                            <i class="bi bi-grid-1x2 me-1"></i>设备大厅
                        </a>
                    </li>

                    <!-- 学生端菜单 -->
                    <c:if test="${sessionScope.loginUser.role == 'STUDENT'}">
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/borrow?action=myList">
                                <i class="bi bi-clipboard-check me-1"></i>我的借用
                            </a>
                        </li>
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/repair?action=list">
                                <i class="bi bi-tools me-1"></i>故障报修
                            </a>
                        </li>
                    </c:if>

                    <!-- 管理员端菜单 -->
                    <c:if test="${sessionScope.loginUser.role == 'ADMIN'}">
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/borrow?action=adminList">
                                <i class="bi bi-kanban me-1"></i>借用审批
                            </a>
                        </li>
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/repair?action=list">
                                <i class="bi bi-tools me-1"></i>报修处理
                            </a>
                        </li>
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/equipment?action=categories">
                                <i class="bi bi-tags me-1"></i>分类管理
                            </a>
                        </li>
                    </c:if>

                    <!-- 个人中心：所有登录用户共用入口 -->
                    <li class="nav-item">
                        <a class="nav-link" href="${pageContext.request.contextPath}/user?action=profile">
                            <i class="bi bi-person-gear me-1"></i>个人中心
                        </a>
                    </li>
                </c:if>
            </ul>

            <!-- 右侧登录状态区域 -->
            <ul class="navbar-nav">
                <c:choose>
                    <c:when test="${not empty sessionScope.loginUser}">
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/user?action=profile">
                                <i class="bi bi-person-circle me-1"></i>${sessionScope.loginUser.realName}
                                <span class="badge ${sessionScope.loginUser.role == 'ADMIN' ? 'bg-primary' : 'bg-success'} ms-1">
                                    ${sessionScope.loginUser.role == 'ADMIN' ? '管理员' : '学生'}
                                </span>
                            </a>
                        </li>
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/user?action=logout">
                                <i class="bi bi-box-arrow-right me-1"></i>退出
                            </a>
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

<div class="container py-4">

    <!-- 统一消息提示条：错误优先于成功 -->
    <c:if test="${not empty requestScope.error or not empty sessionScope.flashError}">
        <div class="alert alert-danger alert-dismissible fade show" role="alert">
            <i class="bi bi-exclamation-circle me-2"></i>
            <c:out value="${not empty requestScope.error ? requestScope.error : sessionScope.flashError}"/>
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
        <c:remove var="flashError" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.flashMsg}">
        <div class="alert alert-success alert-dismissible fade show" role="alert">
            <i class="bi bi-check-circle me-2"></i>
            <c:out value="${sessionScope.flashMsg}"/>
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
        <c:remove var="flashMsg" scope="session"/>
    </c:if>
