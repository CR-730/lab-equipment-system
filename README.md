# 高校实验室设备借用与报修管理系统

> **课程**：Web 开发技术（JavaWeb 期末课程设计）  
> **架构**：原生 JSP + Servlet + JavaBean + Session / Filter + JDBC + MySQL（标准 **MVC + 三层架构**）  
> **详细设计**：见 [docs/系统需求与详细设计文档.md](docs/系统需求与详细设计文档.md)

---

## 一、项目简介

高校实验室的公用设备（开发板、示波器、相机、投影仪等）普遍存在登记靠纸笔、库存不透明、故障设备未隔离、逾期难追踪等问题。本系统面向**实验室管理员**与**学生**两类角色，围绕"人—物—事"三条主线，实现设备台账、借用审批、归还逾期、故障报修与统计看板的完整闭环。

| 角色 | 主要能力 |
| :--- | :--- |
| 学生 `STUDENT` | 注册登录、浏览/搜索设备、申请借用、取消待审、查看我的借用、提交故障报修、查看报修进度、个人中心与修改密码 |
| 管理员 `ADMIN` | 设备台账增删改与上下架、设备分类管理、借用审批（通过/驳回）、确认归还、报修处理、统计看板、个人中心（含学生信息） |

---

## 二、功能概览

| 序号 | 模块 | 学生 | 管理员 | 说明 |
| :---: | :--- | :---: | :---: | :--- |
| 1 | 用户与权限 | 注册/登录/改密 | 登录/改密 | Session 登录态、记住登录、Filter 统一拦截 |
| 2 | 个人中心 | 个人信息 | 个人信息 + 学生信息 | 统一卡片 + 标签页；学生信息不含密码字段 |
| 3 | 设备大厅 | 搜索/筛选/分页 | 搜索/筛选/分页 | 名称模糊搜索、分类与状态筛选、真分页 |
| 4 | 设备维护 | - | 增删改/上下架 | 有历史记录禁止物理删除，改为下架 |
| 5 | 设备分类 | - | 新增/删除 | 字典表驱动表单与筛选；在用分类禁止删除 |
| 6 | 借用与审批 | 申请/取消/我的记录 | 审批/驳回/确认归还 | 审批扣库存、归还复库存、逾期判定（事务） |
| 7 | 故障报修 | 提交/查看自己 | 查看全部/标记已修复 | 报修锁定设备为维修中，修复后恢复（事务） |
| 8 | 统计看板 | - | 待审批/借出中/逾期/维修中 | 纯 SQL 聚合，无额外图表依赖 |

---

## 三、技术架构

```mermaid
%%{init: {"theme": "base", "themeVariables": {"primaryColor": "#ffffff", "primaryTextColor": "#000000", "primaryBorderColor": "#000000", "lineColor": "#000000", "secondaryColor": "#f2f2f2", "tertiaryColor": "#ffffff"}}}%%
flowchart TB
    B["浏览器 / JSP 页面（EL + JSTL + Bootstrap 5）"]
    F["Filter 链：EncodingFilter → AuthFilter"]
    S["Servlet 层：按 action 分发请求"]
    V["Service 层：业务校验 + JDBC 事务"]
    D["DAO 层：PreparedStatement 数据访问"]
    M[("MySQL 8.0")]
    B --> F --> S --> V --> D --> M
    V -->|"转发 / 重定向"| B
```

一次请求的完整链路：

`浏览器 → EncodingFilter（UTF-8）→ AuthFilter（登录态与角色）→ XxxServlet（action 分发）→ XxxService（校验/事务）→ XxxDAO（PreparedStatement）→ MySQL → JSP 渲染`

- **MVC + 三层**：JSP 只负责展示，Servlet 只负责取参、调 Service、转发或重定向，Service 承载业务规则与事务，DAO 只写 SQL。
- **PRG 模式**：写操作完成后重定向，成功/失败提示暂存 Session 并在下次请求展示，避免表单重复提交。
- **权限集中**：所有页面与 action 的访问规则集中在 `AuthFilter` 一处维护。

---

## 四、核心业务流程

### 4.1 设备借用闭环

`学生提交申请（PENDING）→ 管理员审批 → 通过（事务扣减库存，BORROWED）/ 驳回（REJECTED）→ 确认归还（事务恢复库存，RETURNED）`。学生在待审批阶段可自行取消（CANCELLED）；已借出且超过预计归还日期的记录在页面上标红提示逾期。

### 4.2 故障报修闭环

`学生提交报修 → 事务：写入报修单（PENDING）+ 设备置为维修中 → 维修中设备不可借用 → 管理员标记已修复 → 事务：报修单置为 FIXED + 设备恢复正常`。

### 4.3 设备分类字典

分类存放在 `equipment_categories` 表，管理员在"分类管理"页新增或删除；设备表单与设备大厅的分类下拉动态读取该表。分类下仍有设备时禁止删除，保证设备分类始终有效。

> 三条状态机的完整流程图见设计文档"五、系统流程设计"。

---

## 五、数据库设计（5 张表）

| 表名 | 用途 | 关键说明 |
| :--- | :--- | :--- |
| `users` | 用户 | 账号唯一；角色 STUDENT / ADMIN；记住登录令牌摘要 |
| `equipment_categories` | 设备分类字典 | 分类名称唯一，为设备表提供分类取值 |
| `equipments` | 设备台账 | 总量、可用库存、状态（正常/维修中/已下架） |
| `borrow_records` | 借用记录 | 外键关联用户与设备；五种借用状态 |
| `repair_reports` | 报修记录 | 外键关联用户与设备；待维修 / 已修复 |

初始化脚本 [sql/init.sql](sql/init.sql) 会自动建库、建表并写入演示数据（10 个用户、4 个分类、40 台设备、28 条借用记录、6 条报修记录）。

---

## 六、本地快速启动

### 6.1 环境要求

| 组件 | 版本 | 说明 |
| :--- | :--- | :--- |
| Tomcat | **9.x** | 项目使用 `javax.servlet`，勿用 Tomcat 10/11 |
| JDK | 8 / 17 / 25 | Maven 编译目标 1.8 |
| Maven | 3.9+ | 管理依赖并打包 WAR |
| MySQL | 8.0 | 字符集 utf8mb4，库名 `lab_equipment_db` |

### 6.2 启动步骤

1. 执行 `sql/init.sql` 初始化数据库与演示数据。
2. 复制 `src/main/resources/db.properties.example` 为 `db.properties`，填写本机数据库账号密码（该文件已被 `.gitignore` 忽略）。
3. 执行 `mvn clean package` 生成 `target/lab-equipment-system.war`。
4. 将 WAR 部署到 Tomcat（建议上下文路径 `/lab`），启动后访问 `http://localhost:8080/lab/`。
5. 未登录会自动进入登录页；也可在 IDEA 中配置 Tomcat 9 后直接运行。

### 6.3 测试账号

| 角色 | 账号 | 密码 |
| :--- | :--- | :--- |
| 管理员 | `admin` | `123456` |
| 学生 | `20230001` ~ `20230009` | `123456` |

---

## 七、验收测试要点

| 测试项 | 场景 | 预期 |
| :--- | :--- | :--- |
| 权限拦截 | 未登录访问设备列表；学生访问审批/分类接口 | 跳转登录页；提示无权限 |
| 防超借 | 库存为 1 时申请 2 台；借出后再申请 | 均被拦截 |
| 报修联动 | 报修后设备变维修中，再申请借用 | 申请被拒绝 |
| 归还与逾期 | 归还后查库存；构造逾期记录 | 库存准确恢复；显示逾期标识 |
| 分类管理 | 新增分类后在设备表单选择；删除在用分类 | 下拉动态生效；删除被拦截 |
| 翻页与筛选 | 多条件筛选后翻页 | 筛选条件保留，链接路径正确 |

---

## 八、项目结构

```text
src/main/java/com/lab/
├── entity/      实体类（User、Equipment、Category、BorrowRecord、RepairReport）
├── dao/         数据访问层（PreparedStatement）
├── service/     业务层（校验 + 事务）
├── servlet/     控制器（按 action 分发）
├── filter/      EncodingFilter、AuthFilter
└── util/        DBUtil、Page 等公共工具

src/main/webapp/
├── common/      header / footer / pagination 等公共片段
├── static/      Bootstrap、图标、字体与自定义样式
├── *.jsp        登录注册、设备大厅、设备表单、分类管理、借用、报修、个人中心
└── WEB-INF/     web.xml（过滤器顺序与欢迎页）
```

---

## 九、团队分工与协作

| 成员 | 分支 | 负责表 | 负责模块 |
| :--- | :---: | :--- | :--- |
| 成员 A | `dev-a` | `users`、`equipments`、`equipment_categories` | 登录注册改密、记住登录、个人中心、AuthFilter、设备大厅、设备分类、设备增删改与安全删除 |
| 成员 B | `dev-b` | `borrow_records`、`repair_reports` | 借用申请与取消、审批与归还事务、故障报修闭环、统计看板 |

- **分支策略**：`main` 保存可运行版本；`dev-a` / `dev-b` 各自开发；阶段完成后合并回 `main`。
- **跨表契约**：`EquipmentDAO.updateAvailableQty(conn, id, delta)` 与 `updateStatus(conn, id, from, to)` 供事务调用；`BorrowDAO/RepairDAO.hasAny*Records(id)` 供安全删除校验。
- **Filter 顺序**：`EncodingFilter` 必须在 `web.xml` 中排在 `AuthFilter` 之前，保证参数编码先于权限判断。

---

## 十、已知不足与后续方向

- 密码目前为明文存储，后续应改为 BCrypt 等加盐哈希。
- 每次请求新建数据库连接，可引入连接池（Druid / HikariCP）。
- 页面以同步表单提交为主，可对审批、报修等操作局部改为 AJAX。
- 尚未引入单元测试，可为 Service 层补充 JUnit 用例。
