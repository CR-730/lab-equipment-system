<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%-- 公共页面底部：闭合 header.jsp 打开的 .container，并引入 Bootstrap 脚本 --%>

</div><!-- /.container -->
<script src="${pageContext.request.contextPath}/static/vendor/bootstrap/js/bootstrap.bundle.min.js"></script>
<script>
    // 高亮当前页面对应的导航项（按路径与 action 参数匹配）
    (function () {
        var action = new URLSearchParams(location.search).get('action');
        document.querySelectorAll('.navbar-nav .nav-link').forEach(function (link) {
            var url = new URL(link.href);
            if (url.pathname === location.pathname && url.searchParams.get('action') === action) {
                link.classList.add('active');
            }
        });
    })();
</script>
</body>
</html>
