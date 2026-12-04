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
   - 在 MySQL 8.0 中执行 `sql/init.sql`，自动创建 `lab_equipment_db` 库、4 张表以及初始测试数据。
   - 内置测试账号：
     - 管理员：`admin` / `123456`
     - 学生 1：`20230001` / `123456`
     - 学生 2：`20230002` / `123456`
3. **配置本地数据库连接**
   - 复制 `src/main/resources/db.properties.example` 为 `src/main/resources/db.properties`。
   - 修改其中的 `db.username` 和 `db.password` 为你本机 MySQL 的账号密码（`db.properties` 已加入 `.gitignore`，不会被提交到 GitHub）。
4. **IDEA 配置 Tomcat 9 运行**
   - 在 IDEA 右上角 `Add Configuration` → `Tomcat Server (Local)` → 选择本地 **Tomcat 9**。
   - 在 `Deployment` 中添加 `lab-equipment-system:war exploded`，Application context 建议设为 `/lab`（或 `/`）。
   - 启动后访问 `http://localhost:8080/lab/`（或 `http://localhost:8080/`）即可看到公共底座欢迎页。

---

## 三、两人 55 分工与跨表契约

| 成员 | 分支 | 负责数据表 | 负责核心模块 |
| :--- | :---: | :--- | :--- |
| **成员 A** | `dev-a` | `users`、`equipments` | 登录/注册/改密、`AuthFilter` 权限拦截、设备大厅（搜索+真分页）、设备增删改与安全删除 |
| **成员 B** | `dev-b` | `borrow_records`、`repair_reports` | 借用申请与取消、管理员审批与归还（JDBC 事务+逾期判定）、故障报修闭环（事务锁设备）、顶部统计看板 |

### 跨表 DAO 方法契约（零循环依赖）
- **成员 A 在 `EquipmentDAO` 中提供（供 B 在事务中调用）**：
  1. `int updateAvailableQty(Connection conn, int equipmentId, int delta) throws SQLException;`
     - `delta < 0`（审批扣库存）：校验 `status = 'NORMAL' AND available_qty + ? >= 0`
     - `delta > 0`（归还复库存）：**不校验状态**（防止借出后设备报修/下架导致无法归还），仅校验 `available_qty + ? <= total_qty`
  2. `int updateStatus(Connection conn, int equipmentId, String status) throws SQLException;`
- **成员 B 提供（供 A 安全删除设备前校验，防 MySQL 外键报错）**：
  3. `BorrowDAO.hasAnyBorrowRecords(int equipmentId)`（检查是否存在任意历史借用记录）
  4. `RepairDAO.hasAnyRepairRecords(int equipmentId)`（检查是否存在任意历史报修记录）
  - 凡存在任意历史借用/报修记录的设备禁止物理删除，提示管理员改为“下架”。

> **Filter 注册提醒（成员 A 必看）**：`EncodingFilter` 已在 `WEB-INF/web.xml` 中注册并排在第一位，后续开发 `AuthFilter` 时**请勿使用 `@WebFilter`**，直接在 `web.xml` 预留位置取消注释注册，确保编码过滤器永远先于权限过滤器执行，避免中文乱码。

### 并行开发解耦指南（A / B 互不等待，各自独立自测）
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
