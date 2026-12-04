<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
  【临时自测页面 - 与成员 A 联调合并前一键删除】
  用于在成员 A 登录页尚未合并时，快速切换学生/管理员身份以完整自测成员 B 全部模块。
--%>
<c:set var="pageTitle" value="临时模拟登录（dev-b 自测）" scope="request"/>
<%@ include file="/common/header.jsp" %>

<div class="row justify-content-center">
    <div class="col-lg-7">
        <div class="alert alert-warning">
            <strong>【成员 B 临时模拟登录入口】</strong>仅用于 <code>dev-b</code> 分支本地独立自测，与成员 A 联调合并前将与 <code>MockLoginServlet.java</code> 一同删除。
        </div>

        <div class="card p-4 mb-4">
            <h5 class="fw-bold mb-3">一键切换测试账号（来自 sql/init.sql）</h5>

            <c:if test="${not empty sessionScope.loginUser}">
                <div class="alert alert-info d-flex justify-content-between align-items-center">
                    <span>
                        当前已模拟登录：<strong>${sessionScope.loginUser.realName}</strong>
                        （${sessionScope.loginUser.username} / ${sessionScope.loginUser.role}）
                    </span>
                    <a href="${pageContext.request.contextPath}/mockLogin?action=logout" class="btn btn-sm btn-outline-dark">退出登录</a>
                </div>
            </c:if>

            <div class="d-flex flex-wrap gap-2">
                <form action="${pageContext.request.contextPath}/mockLogin" method="post">
                    <input type="hidden" name="userId" value="1">
                    <button type="submit" class="btn btn-primary">以管理员登录（张老师 / admin）</button>
                </form>
                <form action="${pageContext.request.contextPath}/mockLogin" method="post">
                    <input type="hidden" name="userId" value="2">
                    <button type="submit" class="btn btn-outline-primary">以学生 1 登录（李明 / 20230001）</button>
                </form>
                <form action="${pageContext.request.contextPath}/mockLogin" method="post">
                    <input type="hidden" name="userId" value="3">
                    <button type="submit" class="btn btn-outline-primary">以学生 2 登录（王芳 / 20230002）</button>
                </form>
            </div>
        </div>

        <div class="card p-4">
            <h6 class="fw-bold mb-3">成员 B 自测快捷入口</h6>
            <div class="d-flex flex-wrap gap-2">
                <a href="${pageContext.request.contextPath}/borrow?action=toApply" class="btn btn-sm btn-outline-secondary">学生借用申请页</a>
                <a href="${pageContext.request.contextPath}/borrow?action=myList" class="btn btn-sm btn-outline-secondary">我的借用记录</a>
                <a href="${pageContext.request.contextPath}/borrow?action=adminList" class="btn btn-sm btn-outline-secondary">管理员审批看板</a>
                <a href="${pageContext.request.contextPath}/repair?action=list" class="btn btn-sm btn-outline-secondary">故障报修与处理</a>
            </div>
        </div>
    </div>
</div>

</div><!-- 闭合 header.jsp 中打开的 .container -->
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
