-- ============================================================
-- 高校实验室设备借用与报修管理系统 - 数据库初始化脚本
-- 适用版本：MySQL 8.0+
-- 包含：建库 + 4 张核心表 + 初始测试数据
-- ============================================================

CREATE DATABASE IF NOT EXISTS `lab_equipment_db`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE `lab_equipment_db`;

-- 按外键依赖倒序清理旧表，方便反复导入重置测试环境
DROP TABLE IF EXISTS `borrow_records`;
DROP TABLE IF EXISTS `repair_reports`;
DROP TABLE IF EXISTS `equipments`;
DROP TABLE IF EXISTS `users`;

-- ------------------------------------------------------------
-- 1. 用户表（成员 A 维护）
-- ------------------------------------------------------------
CREATE TABLE `users` (
    `id`         INT          NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    `username`   VARCHAR(30)  NOT NULL COMMENT '登录账号/学号（唯一）',
    `password`   VARCHAR(64)  NOT NULL COMMENT '登录密码',
    `real_name`  VARCHAR(30)  NOT NULL COMMENT '真实姓名',
    `role`       VARCHAR(20)  NOT NULL DEFAULT 'STUDENT' COMMENT '角色：STUDENT(学生) / ADMIN(管理员)',
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_users_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ------------------------------------------------------------
-- 2. 设备台账表（成员 A 维护，成员 B 仅通过约定方法联动更新库存/状态）
-- ------------------------------------------------------------
CREATE TABLE `equipments` (
    `id`            INT          NOT NULL AUTO_INCREMENT COMMENT '设备 ID',
    `name`          VARCHAR(60)  NOT NULL COMMENT '设备名称',
    `category`      VARCHAR(30)  NOT NULL COMMENT '设备分类（开发板/仪器仪表/影音设备/其他）',
    `location`      VARCHAR(60)  NOT NULL COMMENT '存放位置',
    `total_qty`     INT          NOT NULL DEFAULT 1 COMMENT '设备总数量',
    `available_qty` INT          NOT NULL DEFAULT 1 COMMENT '当前可用库存',
    `status`        VARCHAR(20)  NOT NULL DEFAULT 'NORMAL' COMMENT '状态：NORMAL(正常) / REPAIRING(维修中) / OFFLINE(已下架)',
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入库时间',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验室设备台账表';

-- ------------------------------------------------------------
-- 3. 故障报修表（成员 B 维护）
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
-- 4. 借用记录表（成员 B 维护）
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
-- 初始测试数据（方便两位成员开局独立开发与联调演示）
-- ============================================================

-- 测试用户（默认密码统一为 123456）
INSERT INTO `users` (`id`, `username`, `password`, `real_name`, `role`) VALUES
(1, 'admin',    '123456', '张老师', 'ADMIN'),
(2, '20230001', '123456', '李明',   'STUDENT'),
(3, '20230002', '123456', '王芳',   'STUDENT');

-- 测试设备（共 8 台，涵盖多种分类与状态）
INSERT INTO `equipments` (`id`, `name`, `category`, `location`, `total_qty`, `available_qty`, `status`) VALUES
(1, 'STM32F407 开发板套件', '开发板',   '实验楼 302 柜 A1', 10, 8, 'NORMAL'),
(2, '树莓派 5 (8GB) 主板',  '开发板',   '实验楼 302 柜 A2',  5, 4, 'NORMAL'),
(3, '数字双通道示波器',     '仪器仪表', '实验楼 305 柜 B1',  4, 4, 'NORMAL'),
(4, '高精度数字万用表',     '仪器仪表', '实验楼 305 柜 B2', 12, 12, 'NORMAL'),
(5, '索尼微单相机 A6400',   '影音设备', '实验楼 401 柜 C1',  2, 2, 'NORMAL'),
(6, '高清无线投影仪',       '影音设备', '实验楼 401 柜 C2',  3, 3, 'REPAIRING'),
(7, '激光测距传感器模块',   '其他',     '实验楼 302 柜 D1', 15, 15, 'NORMAL'),
(8, '旧款逻辑分析仪',       '仪器仪表', '实验楼 305 柜 B3',  2, 2, 'OFFLINE');

-- 测试报修记录（与 6 号设备 REPAIRING 状态对应，另含 1 条已修复历史）
INSERT INTO `repair_reports` (`equipment_id`, `reporter_id`, `description`, `status`, `fixed_at`) VALUES
(6, 2, '投影仪开机后灯泡闪烁，画面偏暗无法正常投屏', 'PENDING', NULL),
(3, 3, '示波器通道 2 探头接触不良，已更换新探头',    'FIXED',   NOW());

-- 测试借用记录（涵盖待审批、已借出、已逾期、已归还、已驳回，方便验证看板与状态流）
INSERT INTO `borrow_records` (`user_id`, `equipment_id`, `borrow_qty`, `reason`, `expected_return_date`, `actual_return_date`, `status`, `reject_reason`) VALUES
(2, 1, 2, '嵌入式课程设计实验',         DATE_ADD(CURDATE(), INTERVAL 5 DAY),  NULL, 'BORROWED', NULL),
(3, 2, 1, '大学生创新训练项目原型验证', DATE_SUB(CURDATE(), INTERVAL 2 DAY),  NULL, 'BORROWED', NULL),
(2, 3, 1, '电路波形调试测试',           DATE_ADD(CURDATE(), INTERVAL 3 DAY),  NULL, 'PENDING',  NULL),
(3, 4, 2, '模电实验测量电阻电压',       DATE_SUB(CURDATE(), INTERVAL 1 DAY),  DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'RETURNED', NULL),
(2, 5, 2, '社团外拍活动借用',           DATE_ADD(CURDATE(), INTERVAL 2 DAY),  NULL, 'REJECTED', '相机为实验室教学专用，非科研/课程用途暂不外借');
