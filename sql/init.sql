-- ============================================================
-- 高校实验室设备借用与报修管理系统 - 数据库初始化脚本
-- 适用版本：MySQL 8.0+
-- 包含：建库 + 5 张核心表 + 演示数据（10 个用户、4 个设备分类、40 台设备、28 条借用记录、6 条报修记录）
-- ============================================================

CREATE DATABASE IF NOT EXISTS `lab_equipment_db`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE `lab_equipment_db`;

-- 按外键依赖倒序清理旧表，方便反复导入重置测试环境
DROP TABLE IF EXISTS `borrow_records`;
DROP TABLE IF EXISTS `repair_reports`;
DROP TABLE IF EXISTS `equipments`;
DROP TABLE IF EXISTS `equipment_categories`;
DROP TABLE IF EXISTS `users`;

-- ------------------------------------------------------------
-- 1. 用户表
-- ------------------------------------------------------------
CREATE TABLE `users` (
    `id`               INT          NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    `username`         VARCHAR(30)  NOT NULL COMMENT '登录账号/学号（唯一）',
    `password`         VARCHAR(64)  NOT NULL COMMENT '登录密码',
    `real_name`        VARCHAR(30)  NOT NULL COMMENT '真实姓名',
    `role`             VARCHAR(20)  NOT NULL DEFAULT 'STUDENT' COMMENT '角色：STUDENT(学生) / ADMIN(管理员)',
    `remember_token`   VARCHAR(64)  NULL DEFAULT NULL COMMENT '“记住登录”令牌的 SHA-256 摘要',
    `remember_expires` DATETIME     NULL DEFAULT NULL COMMENT '“记住登录”令牌过期时间',
    `created_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_users_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ------------------------------------------------------------
-- 2. 设备分类表
-- ------------------------------------------------------------
CREATE TABLE `equipment_categories` (
    `id`         INT         NOT NULL AUTO_INCREMENT COMMENT '分类 ID',
    `name`       VARCHAR(30) NOT NULL COMMENT '分类名称（唯一）',
    `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_category_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备分类字典表';

-- ------------------------------------------------------------
-- 3. 设备台账表
-- ------------------------------------------------------------
CREATE TABLE `equipments` (
    `id`            INT          NOT NULL AUTO_INCREMENT COMMENT '设备 ID',
    `name`          VARCHAR(60)  NOT NULL COMMENT '设备名称',
    `category`      VARCHAR(30)  NOT NULL COMMENT '设备分类（取值来自 equipment_categories.name）',
    `location`      VARCHAR(60)  NOT NULL COMMENT '存放位置',
    `total_qty`     INT          NOT NULL DEFAULT 1 COMMENT '设备总数量',
    `available_qty` INT          NOT NULL DEFAULT 1 COMMENT '当前可用库存',
    `status`        VARCHAR(20)  NOT NULL DEFAULT 'NORMAL' COMMENT '状态：NORMAL(正常) / REPAIRING(维修中) / OFFLINE(已下架)',
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入库时间',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验室设备台账表';

-- ------------------------------------------------------------
-- 4. 故障报修表
-- ------------------------------------------------------------
CREATE TABLE `repair_reports` (
    `id`           INT          NOT NULL AUTO_INCREMENT COMMENT '报修单 ID',
    `equipment_id` INT          NOT NULL COMMENT '报修设备 ID',
    `reporter_id`  INT          NOT NULL COMMENT '报修人 ID',
    `description`  VARCHAR(255) NOT NULL COMMENT '故障描述',
    `status`       VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING(待维修) / FIXED(已修复)',
    `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '报修时间',
    `fixed_at`     DATETIME     NULL DEFAULT NULL COMMENT '修复完成时间',
    PRIMARY KEY (`id`),
    KEY `idx_repair_equipment` (`equipment_id`),
    KEY `idx_repair_reporter` (`reporter_id`),
    CONSTRAINT `fk_repair_equipment` FOREIGN KEY (`equipment_id`) REFERENCES `equipments` (`id`),
    CONSTRAINT `fk_repair_reporter`  FOREIGN KEY (`reporter_id`)  REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备故障报修表';

-- ------------------------------------------------------------
-- 5. 借用记录表
-- ------------------------------------------------------------
CREATE TABLE `borrow_records` (
    `id`                   INT          NOT NULL AUTO_INCREMENT COMMENT '借用记录 ID',
    `user_id`              INT          NOT NULL COMMENT '借用学生 ID',
    `equipment_id`         INT          NOT NULL COMMENT '借用设备 ID',
    `borrow_qty`           INT          NOT NULL DEFAULT 1 COMMENT '借用数量',
    `reason`               VARCHAR(255) NOT NULL COMMENT '借用理由/用途',
    `expected_return_date` DATE         NOT NULL COMMENT '预计归还日期',
    `actual_return_date`   DATE         NULL DEFAULT NULL COMMENT '实际归还日期',
    `status`               VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING(待审批)/BORROWED(已借出)/REJECTED(已驳回)/RETURNED(已归还)/CANCELLED(已取消)',
    `reject_reason`        VARCHAR(255) NULL DEFAULT NULL COMMENT '管理员驳回理由',
    `created_at`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请提交时间',
    PRIMARY KEY (`id`),
    KEY `idx_borrow_user` (`user_id`),
    KEY `idx_borrow_equipment` (`equipment_id`),
    KEY `idx_borrow_status` (`status`),
    CONSTRAINT `fk_borrow_user`      FOREIGN KEY (`user_id`)      REFERENCES `users` (`id`),
    CONSTRAINT `fk_borrow_equipment` FOREIGN KEY (`equipment_id`) REFERENCES `equipments` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备借用记录表';

-- ============================================================
-- 演示数据
-- ============================================================

-- 用户：1 位管理员 + 9 位学生（密码统一为 123456）
INSERT INTO `users` (`id`, `username`, `password`, `real_name`, `role`) VALUES
(1,  'admin',    '123456', '张老师', 'ADMIN'),
(2,  '20230001', '123456', '李明',   'STUDENT'),
(3,  '20230002', '123456', '王芳',   'STUDENT'),
(4,  '20230003', '123456', '赵磊',   'STUDENT'),
(5,  '20230004', '123456', '陈静',   'STUDENT'),
(6,  '20230005', '123456', '刘洋',   'STUDENT'),
(7,  '20230006', '123456', '周婷',   'STUDENT'),
(8,  '20230007', '123456', '吴昊',   'STUDENT'),
(9,  '20230008', '123456', '郑雪',   'STUDENT'),
(10, '20230009', '123456', '孙悦',   'STUDENT');

-- 设备分类字典：管理员可在“分类管理”页面新增/删除，新增设备时的分类下拉即取自本表
INSERT INTO `equipment_categories` (`id`, `name`) VALUES
(1, '开发板'),
(2, '仪器仪表'),
(3, '影音设备'),
(4, '其他');

-- 设备：共 40 台（每页 8 条，设备大厅共 5 页），available_qty = total_qty - 已借出未还数量
INSERT INTO `equipments` (`id`, `name`, `category`, `location`, `total_qty`, `available_qty`, `status`) VALUES
-- 开发板
(1,  'STM32F407 开发板套件',        '开发板',   '实验楼 302 柜 A1',  10, 8,  'NORMAL'),
(2,  '树莓派 5 (8GB) 主板',         '开发板',   '实验楼 302 柜 A2',  5,  4,  'NORMAL'),
(3,  'ESP32-S3 物联网开发板',       '开发板',   '实验楼 302 柜 A3',  20, 17, 'NORMAL'),
(4,  'Arduino Uno R4 开发板',       '开发板',   '实验楼 302 柜 A4',  15, 15, 'NORMAL'),
(5,  'FPGA 开发板 (Artix-7)',       '开发板',   '实验楼 304 柜 A5',  6,  4,  'NORMAL'),
(6,  'Jetson Nano 开发者套件',      '开发板',   '实验楼 304 柜 A6',  4,  4,  'NORMAL'),
(7,  'Micro:bit 智能小车套件',       '开发板',   '实验楼 302 柜 A7',  12, 12, 'NORMAL'),
(8,  'K210 视觉识别开发板',         '开发板',   '实验楼 304 柜 A8',  8,  8,  'REPAIRING'),
(9,  'TI MSP430 低功耗开发板',      '开发板',   '实验楼 302 柜 A9',  10, 10, 'NORMAL'),
(10, 'STM32H7 高性能核心板',        '开发板',   '实验楼 304 柜 A10', 3,  3,  'OFFLINE'),
-- 仪器仪表
(11, '数字双通道示波器',            '仪器仪表', '实验楼 305 柜 B1',  4,  4,  'NORMAL'),
(12, '高精度数字万用表',            '仪器仪表', '实验楼 305 柜 B2',  12, 12, 'NORMAL'),
(13, '函数信号发生器',              '仪器仪表', '实验楼 305 柜 B4',  5,  4,  'NORMAL'),
(14, '直流稳压电源',                '仪器仪表', '实验楼 305 柜 B5',  8,  8,  'NORMAL'),
(15, '频谱分析仪',                   '仪器仪表', '实验楼 305 柜 B6',  2,  2,  'NORMAL'),
(16, '旧款逻辑分析仪',              '仪器仪表', '实验楼 305 柜 B3',  2,  2,  'OFFLINE'),
(17, '频率计/计数器',               '仪器仪表', '实验楼 305 柜 B7',  6,  6,  'NORMAL'),
(18, 'LCR 数字电桥',                '仪器仪表', '实验楼 305 柜 B8',  4,  4,  'NORMAL'),
(19, '手持示波器',                  '仪器仪表', '实验楼 307 柜 B9',  6,  4,  'NORMAL'),
(20, '绝缘电阻测试仪',              '仪器仪表', '实验楼 307 柜 B10', 3,  3,  'NORMAL'),
(21, '数据采集卡 (DAQ)',            '仪器仪表', '实验楼 307 柜 B11', 7,  7,  'NORMAL'),
(22, '电子负载仪',                  '仪器仪表', '实验楼 307 柜 B12', 4,  4,  'REPAIRING'),
-- 影音设备
(23, '索尼微单相机 A6400',          '影音设备', '实验楼 401 柜 C1',  2,  2,  'NORMAL'),
(24, '高清无线投影仪',              '影音设备', '实验楼 401 柜 C2',  3,  3,  'REPAIRING'),
(25, '4K 运动相机',                 '影音设备', '实验楼 401 柜 C3',  6,  4,  'NORMAL'),
(26, '无线领夹麦克风',              '影音设备', '实验楼 401 柜 C4',  10, 10, 'NORMAL'),
(27, '三脚架与滑轨套装',            '影音设备', '实验楼 401 柜 C5',  8,  7,  'NORMAL'),
(28, '补光灯与柔光箱',              '影音设备', '实验楼 401 柜 C6',  5,  5,  'NORMAL'),
(29, '便携式录音笔',                '影音设备', '实验楼 401 柜 C7',  12, 12, 'NORMAL'),
(30, '视频采集卡',                  '影音设备', '实验楼 401 柜 C8',  6,  6,  'NORMAL'),
-- 其他
(31, '激光测距传感器模块',          '其他',     '实验楼 201 柜 D1',  15, 15, 'NORMAL'),
(32, '3D 打印机 (FDM)',             '其他',     '实验楼 108 柜 D2',  4,  3,  'NORMAL'),
(33, '桌面级激光雕刻机',            '其他',     '实验楼 108 柜 D3',  2,  2,  'NORMAL'),
(34, '电烙铁焊接工作站',            '其他',     '实验楼 201 柜 D4',  10, 10, 'NORMAL'),
(35, '六轴机械臂教学套件',          '其他',     '实验楼 108 柜 D5',  3,  3,  'NORMAL'),
(36, '无人机飞行平台',              '其他',     '实验楼 405 柜 D6',  5,  4,  'NORMAL'),
(37, '智能温湿度采集终端',          '其他',     '实验楼 201 柜 D7',  20, 20, 'NORMAL'),
(38, '齿轮传动演示教具',            '其他',     '实验楼 108 柜 D8',  9,  9,  'OFFLINE'),
(39, '电子元器件实验箱',            '其他',     '实验楼 201 柜 D9',  14, 14, 'NORMAL'),
(40, '高清内窥镜检测仪',            '其他',     '实验楼 108 柜 D10', 3,  3,  'NORMAL');

-- 报修记录：3 条待维修（对应 8/22/24 号设备的 REPAIRING 状态）+ 3 条已修复
INSERT INTO `repair_reports` (`equipment_id`, `reporter_id`, `description`, `status`, `created_at`, `fixed_at`) VALUES
(8,  4, 'K210 开发板摄像头接口无输出，重启后仍无法识别',       'PENDING', DATE_SUB(NOW(), INTERVAL 9 DAY),  NULL),
(22, 5, '电子负载仪恒流模式无法设定电流值，面板按键无响应',   'PENDING', DATE_SUB(NOW(), INTERVAL 4 DAY),  NULL),
(24, 2, '投影仪开机后灯泡闪烁，画面偏暗无法正常投屏',         'PENDING', DATE_SUB(NOW(), INTERVAL 1 DAY),  NULL),
(11, 3, '示波器通道 2 探头接触不良，已更换新探头',             'FIXED',   DATE_SUB(NOW(), INTERVAL 20 DAY), DATE_SUB(NOW(), INTERVAL 17 DAY)),
(19, 6, '手持示波器电池续航异常，充满电后半小时即关机',       'FIXED',   DATE_SUB(NOW(), INTERVAL 12 DAY), DATE_SUB(NOW(), INTERVAL 10 DAY)),
(12, 2, '万用表蜂鸣档不响，已重新焊接表笔接口',               'FIXED',   DATE_SUB(NOW(), INTERVAL 30 DAY), DATE_SUB(NOW(), INTERVAL 28 DAY));

-- 借用记录：已借出 11 / 待审批 6 / 已归还 7 / 已驳回 2 / 已取消 2（共 28 条，共 4 页）
INSERT INTO `borrow_records` (`user_id`, `equipment_id`, `borrow_qty`, `reason`, `expected_return_date`, `actual_return_date`, `status`, `reject_reason`, `created_at`) VALUES
-- 已借出（其中王芳借树莓派一条已逾期）
(2, 1,  2, '嵌入式课程设计实验',         DATE_ADD(CURDATE(), INTERVAL 5 DAY),   NULL,                             'BORROWED', NULL, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(3, 2,  1, '大学生创新训练项目原型验证', DATE_SUB(CURDATE(), INTERVAL 2 DAY),   NULL,                             'BORROWED', NULL, DATE_SUB(NOW(), INTERVAL 16 DAY)),
(4, 3,  2, '物联网课程作业联调',         DATE_ADD(CURDATE(), INTERVAL 10 DAY),  NULL,                             'BORROWED', NULL, DATE_SUB(NOW(), INTERVAL 6 DAY)),
(5, 3,  1, '智能家居原型开发',           DATE_ADD(CURDATE(), INTERVAL 14 DAY),  NULL,                             'BORROWED', NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(6, 5,  2, 'FPGA 数字电路课程实验',      DATE_ADD(CURDATE(), INTERVAL 7 DAY),   NULL,                             'BORROWED', NULL, DATE_SUB(NOW(), INTERVAL 8 DAY)),
(2, 13, 1, '电路波形调试测试',           DATE_ADD(CURDATE(), INTERVAL 9 DAY),   NULL,                             'BORROWED', NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(7, 19, 2, '现场信号采集与调试',         DATE_ADD(CURDATE(), INTERVAL 12 DAY),  NULL,                             'BORROWED', NULL, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(8, 25, 2, '校园科技节活动跟拍',         DATE_ADD(CURDATE(), INTERVAL 6 DAY),   NULL,                             'BORROWED', NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(9, 27, 1, '毕业设计作品拍摄',           DATE_ADD(CURDATE(), INTERVAL 15 DAY),  NULL,                             'BORROWED', NULL, DATE_SUB(NOW(), INTERVAL 7 DAY)),
(3, 32, 1, '机器人外壳打样',             DATE_ADD(CURDATE(), INTERVAL 4 DAY),   NULL,                             'BORROWED', NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(4, 36, 1, '航拍测绘课程实践',           DATE_ADD(CURDATE(), INTERVAL 3 DAY),   NULL,                             'BORROWED', NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
-- 待审批
(2, 3,  1, '单片机课程设计验证',         DATE_ADD(CURDATE(), INTERVAL 3 DAY),   NULL,                             'PENDING',  NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(4, 11, 1, '信号与系统课程实验',         DATE_ADD(CURDATE(), INTERVAL 2 DAY),   NULL,                             'PENDING',  NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(5, 31, 2, '传感器课程设计',             DATE_ADD(CURDATE(), INTERVAL 8 DAY),   NULL,                             'PENDING',  NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(6, 7,  1, '嵌入式竞赛备赛',             DATE_ADD(CURDATE(), INTERVAL 20 DAY),  NULL,                             'PENDING',  NULL, DATE_SUB(NOW(), INTERVAL 4 HOUR)),
(9, 4,  2, 'Arduino 入门教学演示',        DATE_ADD(CURDATE(), INTERVAL 5 DAY),   NULL,                             'PENDING',  NULL, DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(10, 21, 1, '数据采集课程实验',           DATE_ADD(CURDATE(), INTERVAL 6 DAY),   NULL,                             'PENDING',  NULL, DATE_SUB(NOW(), INTERVAL 30 MINUTE)),
-- 已归还（其中孙悦借手持示波器一条为逾期归还）
(3, 4,  2, '模电实验测量电阻电压',       DATE_SUB(CURDATE(), INTERVAL 14 DAY),  DATE_SUB(CURDATE(), INTERVAL 13 DAY), 'RETURNED', NULL, DATE_SUB(NOW(), INTERVAL 15 DAY)),
(2, 23, 1, '课程宣传片拍摄',             DATE_SUB(CURDATE(), INTERVAL 10 DAY),  DATE_SUB(CURDATE(), INTERVAL 11 DAY), 'RETURNED', NULL, DATE_SUB(NOW(), INTERVAL 13 DAY)),
(5, 34, 1, '焊接练习',                   DATE_SUB(CURDATE(), INTERVAL 18 DAY),  DATE_SUB(CURDATE(), INTERVAL 18 DAY), 'RETURNED', NULL, DATE_SUB(NOW(), INTERVAL 21 DAY)),
(4, 1,  1, '物联网实验',                 DATE_SUB(CURDATE(), INTERVAL 22 DAY),  DATE_SUB(CURDATE(), INTERVAL 21 DAY), 'RETURNED', NULL, DATE_SUB(NOW(), INTERVAL 25 DAY)),
(6, 12, 1, '电路参数测量',               DATE_SUB(CURDATE(), INTERVAL 9 DAY),   DATE_SUB(CURDATE(), INTERVAL 9 DAY),  'RETURNED', NULL, DATE_SUB(NOW(), INTERVAL 11 DAY)),
(7, 33, 1, '创客项目外壳打样',           DATE_SUB(CURDATE(), INTERVAL 25 DAY),  DATE_SUB(CURDATE(), INTERVAL 24 DAY), 'RETURNED', NULL, DATE_SUB(NOW(), INTERVAL 27 DAY)),
(10, 19, 1, '现场信号采集',               DATE_SUB(CURDATE(), INTERVAL 10 DAY),  DATE_SUB(CURDATE(), INTERVAL 8 DAY),  'RETURNED', NULL, DATE_SUB(NOW(), INTERVAL 19 DAY)),
-- 已驳回
(2,  23, 2, '社团外拍活动借用',           DATE_ADD(CURDATE(), INTERVAL 2 DAY),   NULL,                             'REJECTED', '相机为实验室教学专用，非科研/课程用途暂不外借', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(8, 23, 1, '个人旅行拍摄',               DATE_ADD(CURDATE(), INTERVAL 9 DAY),   NULL,                             'REJECTED', '微单相机仅限教学与科研用途',                   DATE_SUB(NOW(), INTERVAL 9 DAY)),
-- 已取消
(10, 25, 1, '临时取消',                   DATE_ADD(CURDATE(), INTERVAL 4 DAY),   NULL,                             'CANCELLED', NULL, DATE_SUB(NOW(), INTERVAL 6 DAY)),
(3, 15, 1, '改用其他设备',               DATE_ADD(CURDATE(), INTERVAL 7 DAY),   NULL,                             'CANCELLED', NULL, DATE_SUB(NOW(), INTERVAL 11 DAY));
