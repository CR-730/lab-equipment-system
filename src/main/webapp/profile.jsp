<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="个人中心 - 高校实验室设备借用与报修管理系统" scope="request"/>
<%@ include file="/common/header.jsp" %>

<div class="page-header">
    <div>
        <h4>个人中心</h4>
        <p class="page-sub">查看账号信息、修改登录密码<c:if test="${sessionScope.loginUser.role == 'ADMIN'}">，并查看已注册学生</c:if></p>
    </div>
</div>

<div class="card">
    <div class="card-body p-4">

        <%-- 个人中心内部子模块：个人信息（全部用户）/ 学生信息（仅管理员） --%>
        <ul class="nav nav-tabs profile-tabs" role="tablist">
            <li class="nav-item" role="presentation">
                <button class="nav-link active" id="infoTab" data-bs-toggle="tab" data-bs-target="#infoPane"
                        type="button" role="tab">
                    <i class="bi bi-person-vcard me-1"></i>个人信息
                </button>
            </li>
            <c:if test="${sessionScope.loginUser.role == 'ADMIN'}">
                <li class="nav-item" role="presentation">
                    <button class="nav-link" id="studentsTab" data-bs-toggle="tab" data-bs-target="#studentsPane"
                            type="button" role="tab">
                        <i class="bi bi-people me-1"></i>学生信息
                        <span class="badge bg-secondary ms-1">${fn:length(students)}</span>
                    </button>
                </li>
            </c:if>
        </ul>

        <div class="tab-content pt-4">
            <%-- 子模块一：个人信息 + 修改密码 --%>
            <div class="tab-pane fade show active" id="infoPane" role="tabpanel">
                <div class="row g-4">
                    <div class="col-lg-5">
                        <h6 class="profile-block-title">账号资料</h6>
                        <dl class="row mb-0 profile-dl">
                            <dt class="col-5 col-md-4 text-muted">账号 / 学号</dt>
                            <dd class="col-7 col-md-8"><c:out value="${sessionScope.loginUser.username}"/></dd>

                            <dt class="col-5 col-md-4 text-muted">姓名</dt>
                            <dd class="col-7 col-md-8"><c:out value="${sessionScope.loginUser.realName}"/></dd>

                            <dt class="col-5 col-md-4 text-muted">角色</dt>
                            <dd class="col-7 col-md-8">
                                <span class="badge ${sessionScope.loginUser.role == 'ADMIN' ? 'bg-primary' : 'bg-success'}">
                                    ${sessionScope.loginUser.role == 'ADMIN' ? '管理员' : '学生'}
                                </span>
                            </dd>

                            <dt class="col-5 col-md-4 text-muted">注册时间</dt>
                            <dd class="col-7 col-md-8 mb-0">
                                <fmt:formatDate value="${sessionScope.loginUser.createdAt}" pattern="yyyy-MM-dd HH:mm"/>
                            </dd>
                        </dl>
                    </div>

                    <div class="col-lg-7">
                        <h6 class="profile-block-title">修改密码</h6>
                        <form method="post" action="${pageContext.request.contextPath}/user?action=changePwd" id="passwordForm">
                            <div class="mb-3">
                                <label class="form-label" for="oldPassword">原密码</label>
                                <input type="password" class="form-control" id="oldPassword" name="oldPassword"
                                       required maxlength="64" placeholder="请输入当前密码" autocomplete="current-password">
                            </div>
                            <div class="row">
                                <div class="col-md-6 mb-3">
                                    <label class="form-label" for="newPassword">新密码</label>
                                    <input type="password" class="form-control" id="newPassword" name="newPassword"
                                           required maxlength="64" placeholder="请输入新密码" autocomplete="new-password">
                                </div>
                                <div class="col-md-6 mb-3">
                                    <label class="form-label" for="confirmPassword">确认新密码</label>
                                    <input type="password" class="form-control" id="confirmPassword" name="confirmPassword"
                                           required maxlength="64" placeholder="请再次输入新密码" autocomplete="new-password">
                                </div>
                            </div>
                            <button type="submit" class="btn btn-primary">保存修改</button>
                        </form>
                    </div>
                </div>
            </div>

            <%-- 子模块二：学生信息（仅管理员可见，不查询密码字段） --%>
            <c:if test="${sessionScope.loginUser.role == 'ADMIN'}">
                <div class="tab-pane fade" id="studentsPane" role="tabpanel">
                    <div class="d-flex justify-content-between align-items-center mb-3">
                        <span class="text-muted" style="font-size: 13.5px;">
                            系统内共注册 <strong class="text-primary">${fn:length(students)}</strong> 名学生，仅展示基础信息（不包含密码）
                        </span>
                    </div>
                    <c:choose>
                        <c:when test="${empty students}">
                            <div class="text-center text-muted py-5">
                                <i class="bi bi-inbox fs-3 d-block mb-2"></i>暂无注册学生
                            </div>
                        </c:when>
                        <c:otherwise>
                            <div class="table-responsive">
                                <table class="table table-hover align-middle mb-0">
                                    <thead>
                                    <tr>
                                        <th style="width: 70px;">序号</th>
                                        <th>学号 / 账号</th>
                                        <th>姓名</th>
                                        <th>角色</th>
                                        <th>注册时间</th>
                                    </tr>
                                    </thead>
                                    <tbody>
                                    <c:forEach items="${students}" var="stu" varStatus="st">
                                        <tr>
                                            <td class="text-muted">${st.index + 1}</td>
                                            <td class="cell-main"><c:out value="${stu.username}"/></td>
                                            <td><c:out value="${stu.realName}"/></td>
                                            <td><span class="badge bg-success">学生</span></td>
                                            <td class="text-muted">
                                                <fmt:formatDate value="${stu.createdAt}" pattern="yyyy-MM-dd HH:mm"/>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                    </tbody>
                                </table>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </c:if>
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
