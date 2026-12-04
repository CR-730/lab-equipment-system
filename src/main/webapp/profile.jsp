<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="个人中心 - 高校实验室设备借用与报修管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<div class="row g-4">
    <div class="col-lg-5">
        <div class="card p-4">
            <h5 class="fw-bold mb-3">个人信息</h5>
            <dl class="row mb-0 small">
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
                <dd class="col-8 mb-0">${sessionScope.loginUser.createdAt}</dd>
            </dl>
        </div>
    </div>

    <div class="col-lg-7">
        <div class="card p-4">
            <h5 class="fw-bold mb-3">修改密码</h5>

            <c:if test="${not empty param.msg}">
                <div class="alert alert-success"><c:out value="${param.msg}"/></div>
            </c:if>

            <form method="post" action="${pageContext.request.contextPath}/user?action=changePwd" id="passwordForm">
                <div class="mb-3">
                    <label class="form-label" for="oldPassword">原密码</label>
                    <input type="password" class="form-control" id="oldPassword" name="oldPassword"
                           required maxlength="64" placeholder="请输入当前密码">
                </div>
                <div class="mb-3">
                    <label class="form-label" for="newPassword">新密码</label>
                    <input type="password" class="form-control" id="newPassword" name="newPassword"
                           required maxlength="64" placeholder="请输入新密码">
                </div>
                <div class="mb-3">
                    <label class="form-label" for="confirmPassword">确认新密码</label>
                    <input type="password" class="form-control" id="confirmPassword" name="confirmPassword"
                           required maxlength="64" placeholder="请再次输入新密码">
                </div>
                <button type="submit" class="btn btn-primary">保存修改</button>
            </form>
        </div>
    </div>
</div>

</div><!-- 闭合 header.jsp 中打开的 .container -->
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script>
    // 前端双重校验：两次输入的新密码必须一致
    document.getElementById('passwordForm').addEventListener('submit', function (event) {
        var newPassword = document.getElementById('newPassword').value;
        var confirmPassword = document.getElementById('confirmPassword').value;
        if (newPassword !== confirmPassword) {
            event.preventDefault();
            alert('两次输入的新密码不一致，请重新输入');
        }
    });
</script>
</body>
</html>
