# 高校实验室设备借用与报修管理系统

> **课程**：Web 开发技术（JavaWeb 期末课程设计）  
> **架构**：原生 JSP + Servlet + JavaBean + Session / Filter + JDBC + MySQL（标准 **MVC + 三层架构**）  
> **详细需求与接口设计**：见 [docs/系统需求与详细设计文档.md](docs/系统需求与详细设计文档.md)

---

## 一、统一开发环境（请务必保持一致！）

为避免两人本地运行报错或 `javax` / `jakarta` 包名冲突，请统一使用以下环境：

| 组件 | 推荐/统一版本 | 说明 |
| :--- | :--- | :--- |
| **Web 容器** | **Apache Tomcat 9.x** | 本项目使用 `javax.servlet.*`（Servlet 4.0），**请勿使用 Tomcat 10/11** |
| **JDK** | **JDK 8 / 17 / 25**（Maven 编译目标 `1.8`） | 兼容常见 JDK 版本，建议 IDEA Project SDK 设为 8 或 17 |
| **构建工具** | **Maven 3.9+** | 自动管理 Servlet / JSP / JSTL / MySQL 驱动依赖 |
| **数据库** | **MySQL 8.0** | 字符集 `utf8mb4`，库名 `lab_equipment_db` |
| **IDE** | IntelliJ IDEA | 打开 `pom.xml` 导入为 Maven 项目，配置 Tomcat 9 启动 |

---

## 二、本地快速启动步骤（队友拉取仓库后按顺序做）

1. **拉取仓库并切到自己的开发分支**
   ```bash
   git clone https://github.com/CR-730/lab-equipment-system.git
   cd lab-equipment-system

   # 成员 A 执行：
   git checkout -b dev-a origin/dev-a

   # 成员 B 执行：
   git checkout -b dev-b origin/dev-b
   ```
2. **初始化 MySQL 数据库**
   - 在 MySQL 8.0 中执行 `sql/init.sql`，自动创建 `lab_equipment_db` 库、5 张表（含设备分类字典表）以及初始测试数据。
   - 内置测试账号：
     - 管理员：`admin` / `123456`
     - 学生：`20230001` ~ `20230009`（密码均为 `123456`，共 9 个学生账号）
   - 演示数据规模：40 台设备（设备大厅 5 页）、28 条借用记录（4 页）、6 条报修记录。
3. **配置本地数据库连接**
   - 复制 `src/main/resources/db.properties.example` 为 `src/main/resources/db.properties`。
   - 修改其中的 `db.username` 和 `db.password` 为你本机 MySQL 的账号密码（`db.properties` 已加入 `.gitignore`，不会被提交到 GitHub）。
4. **IDEA 配置 Tomcat 9 运行**
   - 在 IDEA 右上角 `Add Configuration` → `Tomcat Server (Local)` → 选择本地 **Tomcat 9**。
   - 在 `Deployment` 中添加 `lab-equipment-system:war exploded`，Application context 建议设为 `/lab`（或 `/`）。
   - 启动后访问 `http://localhost:8080/lab/`（或 `http://localhost:8080/`）即可自动跳转到登录页（已登录则直接进入设备大厅）。

---

## 三、两人 55 分工与跨表契约

| 成员 | 分支 | 负责数据表 | 负责核心模块 |
| :--- | :---: | :--- | :--- |
| **成员 A** | `dev-a` | `users`、`equipments`、`equipment_categories` | 登录/注册/改密、个人中心（个人信息/学生信息）、`AuthFilter` 权限拦截、设备大厅（搜索+真分页）、设备分类管理、设备增删改与安全删除 |
| **成员 B** | `dev-b` | `borrow_records`、`repair_reports` | 借用申请与取消、管理员审批与归还（JDBC 事务+逾期判定）、故障报修闭环（事务锁设备）、顶部统计看板 |

### 跨表 DAO 方法契约（零循环依赖）
- **成员 A 在 `EquipmentDAO` 中提供（供 B 在事务中调用）**：
  1. `int updateAvailableQty(Connection conn, int equipmentId, int delta) throws SQLException;`
     - `delta < 0`（审批扣库存）：校验 `status = 'NORMAL' AND available_qty + ? >= 0`
     - `delta > 0`（归还复库存）：**不校验状态**（防止借出后设备报修/下架导致无法归还），仅校验 `available_qty + ? <= total_qty`
  2. `int updateStatus(Connection conn, int equipmentId, String from, String to) throws SQLException;`
     - 条件更新：`UPDATE equipments SET status = ? WHERE id = ? AND status = ?`，仅当设备当前状态为 `from` 时才改为 `to`，返回受影响行数（0 表示状态已变化，调用方应回滚）
- **成员 B 提供（供 A 安全删除设备前校验，防 MySQL 外键报错）**：
  3. `BorrowDAO.hasAnyBorrowRecords(int equipmentId)`（检查是否存在任意历史借用记录）
  4. `RepairDAO.hasAnyRepairRecords(int equipmentId)`（检查是否存在任意历史报修记录）
  - 凡存在任意历史借用/报修记录的设备禁止物理删除，提示管理员改为“下架”。

> **Filter 注册提醒（成员 A 必看）**：`EncodingFilter` 已在 `WEB-INF/web.xml` 中注册并排在第一位，后续开发 `AuthFilter` 时**请勿使用 `@WebFilter`**，直接在 `web.xml` 预留位置取消注释注册，确保编码过滤器永远先于权限过滤器执行，避免中文乱码。

### 已完成的集成（dev-a 合并 dev-b）

- 两人的模块已合并，`MockLoginServlet` 模拟登录入口已删除，所有页面均需通过 `login.jsp` 登录。
- **权限隔离统一在 `AuthFilter` 中实现**：管理员功能（设备增删改、审批、修复）与学生功能（申请借用、取消、报修）按 `action` 白名单拦截，菜单也按角色分别显示。
- **记住登录**：登录页勾选后写入 HttpOnly Cookie（7 天有效），数据库只保存令牌的 SHA-256 摘要而非密码；退出登录或修改密码即作废令牌。
- **个人中心**：导航栏显式入口；内部按角色分为“个人信息”（含修改密码）与“学生信息”（仅管理员可见，不查询/展示密码）两个子模块。
- **设备分类自定义**：分类存放在 `equipment_categories` 字典表，管理员可在“分类管理”页新增/删除分类；分类下仍有设备时禁止删除，设备表单的分类下拉动态取值。
- 公共代码：`BaseServlet`（统一取参 / 提示 / Cookie）、`Page<T>`（通用分页 bean）、`/common/pagination.jsp`（通用分页条）、`/common/header.jsp` + `footer.jsp`（统一母版与一次性提示）。

### 并行开发解耦指南（历史记录，合并前适用）
- **成员 A（`dev-a`）不等 B 也能完整跑通**：
  - 仅在“删除设备”时依赖 B 的 `hasAnyBorrowRecords` / `hasAnyRepairRecords`。开发阶段可先在删除方法里留一行 `// TODO: 联调时接入 B 的历史记录校验`（临时放行或直接用简单 SQL 测试），其余登录、权限拦截、设备分页 CRUD 可 100% 独立完成自测。
- **成员 B（`dev-b`）不等 A 也能完整跑通**：
  - 本地自测阶段可临时写一个模拟登录入口（联调合并前删除），往 Session 写入 `loginUser`（如学生 `id=2, role="STUDENT"` 或管理员 `id=1, role="ADMIN"`），即可在浏览器完整跑通借用、审批、归还、报修与看板流程。
  - 涉及 `equipments` 库存/状态联动的事务方法，联调合并到 `main` 时统一调用 A 的 `EquipmentDAO.updateAvailableQty` 与 `EquipmentDAO.updateStatus` 即可。

---

## 四、Git 协作规范（简洁 3 条）

1. **`main` 保持随时可运行**：不要直接往 `main` 推半成品，所有开发在 `dev-a` / `dev-b` 进行。
2. **每天提交备份**：提交备注写清模块，例如 `feat(A): 完成设备多条件搜索与分页`、`feat(B): 完成借用审批事务`。
3. **阶段合并同步**：完成模块后在 GitHub 提 Pull Request 合并到 `main`，另一方执行 `git pull origin main` 同步最新代码。
