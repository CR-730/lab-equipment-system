<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="个人中心 - 高校实验室设备借用与报修管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<div class="page-header">
    <div>
        <h4>个人中心</h4>
        <p class="page-sub">查看账号信息，修改登录密码</p>
    </div>
</div>

<div class="row g-4">
    <div class="col-lg-5">
        <div class="card p-4">
            <h5 class="fw-bold mb-3">个人信息</h5>
            <dl class="row mb-0">
                <dt class="col-4 text-muted">账号 / 学号</dt>
                <dd class="col-8"><c:out value="${sessionScope.loginUser.username}"/></dd>

                <dt class="col-4 text-muted">姓名</dt>
                <dd class="col-8"><c:out value="${sessionScope.loginUser.realName}"/></dd>

                <dt class="col-4 text-muted">角色</dt>
                <dd class="col-8">
                    <span class="badge ${sessionScope.loginUser.role == 'ADMIN' ? 'bg-primary' : 'bg-success'}">
                        ${sessionScope.loginUser.role == 'ADMIN' ? '管理员' : '学生'}
                    </span>
                </dd>

                <dt class="col-4 text-muted">注册时间</dt>
                <dd class="col-8 mb-0">
                    <fmt:formatDate value="${sessionScope.loginUser.createdAt}" pattern="yyyy-MM-dd HH:mm"/>
                </dd>
            </dl>
        </div>
    </div>

    <div class="col-lg-7">
        <div class="card p-4">
            <h5 class="fw-bold mb-3">修改密码</h5>

            <form method="post" action="${pageContext.request.contextPath}/user?action=changePwd" id="passwordForm">
                <div class="mb-3">
                    <label class="form-label" for="oldPassword">原密码</label>
                    <input type="password" class="form-control" id="oldPassword" name="oldPassword"
                           required maxlength="64" placeholder="请输入当前密码">
                </div>
                <div class="row">
                    <div class="col-md-6 mb-3">
                        <label class="form-label" for="newPassword">新密码</label>
                        <input type="password" class="form-control" id="newPassword" name="newPassword"
                               required maxlength="64" placeholder="请输入新密码">
                    </div>
                    <div class="col-md-6 mb-3">
                        <label class="form-label" for="confirmPassword">确认新密码</label>
                        <input type="password" class="form-control" id="confirmPassword" name="confirmPassword"
                               required maxlength="64" placeholder="请再次输入新密码">
                    </div>
                </div>
                <button type="submit" class="btn btn-primary">保存修改</button>
            </form>
        </div>
    </div>
</div>

<script>
    // 前端双重校验：两次输入的新密码必须一致
    document.getElementById('passwordForm').addEventListener('submit', function (event) {
        if (document.getElementById('newPassword').value !== document.getElementById('confirmPassword').value) {
            event.preventDefault();
            alert('两次输入的新密码不一致，请重新输入');
        }
    });
</script>
<%@ include file="/common/footer.jsp" %>
