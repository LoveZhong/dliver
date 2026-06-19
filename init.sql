-- ============================================
-- 快递驿站管理系统 - MySQL 初始化脚本
-- 说明：可重复执行，不会丢失已有数据
-- ============================================

CREATE DATABASE IF NOT EXISTS express_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE express_db;

-- ============================================
-- 员工表（管理员 + 驿站员工）
-- ============================================
CREATE TABLE IF NOT EXISTS employee (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    real_name VARCHAR(50) NOT NULL,
    phone VARCHAR(20),
    role VARCHAR(20) NOT NULL DEFAULT 'STAFF' COMMENT 'SUPER_ADMIN超级管理员/ADMIN管理员/STAFF员工',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
    deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工表';

-- ============================================
-- 快递公司表（name 唯一，防止重复插入）
-- ============================================
CREATE TABLE IF NOT EXISTS express_company (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(50),
    status TINYINT NOT NULL DEFAULT 1,
    deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='快递公司表';

-- 确保UNIQUE INDEX存在（兼容schema.sql建的表没有此索引）
SET @idx_exists := (SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = 'express_db' AND TABLE_NAME = 'express_company' AND INDEX_NAME = 'idx_company_name');
SET @sql := IF(@idx_exists = 0, 'ALTER TABLE express_company ADD UNIQUE INDEX idx_company_name (name)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ============================================
-- 货架表
-- ============================================
CREATE TABLE IF NOT EXISTS shelf (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    shelf_code VARCHAR(20) NOT NULL UNIQUE COMMENT 'A01-01格式',
    area VARCHAR(10) COMMENT '区域',
    status TINYINT NOT NULL DEFAULT 1,
    deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='货架表';

-- ============================================
-- 取件人表（新增）
-- ============================================
CREATE TABLE IF NOT EXISTS recipient (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '登录账号（手机号）',
    password VARCHAR(255) NOT NULL COMMENT 'BCrypt加密密码',
    real_name VARCHAR(50) NOT NULL COMMENT '真实姓名',
    phone VARCHAR(20) NOT NULL UNIQUE COMMENT '手机号',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1正常 0禁用',
    deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='取件人表';

-- ============================================
-- 快递记录表（添加取件人关联 + 代取人字段）
-- ============================================
CREATE TABLE IF NOT EXISTS express_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tracking_number VARCHAR(100) NOT NULL COMMENT '快递单号',
    express_company VARCHAR(100) NOT NULL COMMENT '快递公司',
    receiver_name VARCHAR(50) COMMENT '收件人姓名',
    receiver_phone VARCHAR(20) COMMENT '收件人手机号',
    recipient_id BIGINT COMMENT '关联取件人ID',
    pickup_code VARCHAR(6) NOT NULL COMMENT '6位取件码',
    shelf_code VARCHAR(20) COMMENT '货架编号',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待取/PICKED已取/ABNORMAL异常/RETURN退回',
    abnormal_reason VARCHAR(255) COMMENT '异常原因',
    inbound_time DATETIME NOT NULL COMMENT '入库时间',
    pickup_time DATETIME COMMENT '取件时间',
    inbound_operator_id BIGINT COMMENT '入库操作人ID',
    inbound_operator_name VARCHAR(50) COMMENT '入库操作人',
    pickup_operator_id BIGINT COMMENT '取件操作人ID',
    pickup_operator_name VARCHAR(50) COMMENT '取件操作人',
    proxy_employee_id BIGINT COMMENT '代取员工ID',
    proxy_employee_name VARCHAR(50) COMMENT '代取员工姓名',
    proxy_time DATETIME COMMENT '代取时间',
    deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_tracking (tracking_number),
    INDEX idx_phone (receiver_phone),
    INDEX idx_pickup_code (pickup_code),
    INDEX idx_status (status),
    INDEX idx_inbound_time (inbound_time),
    INDEX idx_shelf (shelf_code),
    INDEX idx_recipient_id (recipient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='快递记录表';

-- ============================================
-- 如果 express_record 表已存在，补全新字段（兼容旧表）
-- ============================================
SET @exists := (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'express_db' AND TABLE_NAME = 'express_record' AND COLUMN_NAME = 'recipient_id');
SET @sql := IF(@exists = 0, 'ALTER TABLE express_record ADD COLUMN recipient_id BIGINT COMMENT ''关联取件人ID'' AFTER receiver_phone', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @exists := (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'express_db' AND TABLE_NAME = 'express_record' AND COLUMN_NAME = 'proxy_employee_id');
SET @sql := IF(@exists = 0, 'ALTER TABLE express_record ADD COLUMN proxy_employee_id BIGINT COMMENT ''代取员工ID'' AFTER pickup_operator_name', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @exists := (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'express_db' AND TABLE_NAME = 'express_record' AND COLUMN_NAME = 'proxy_employee_name');
SET @sql := IF(@exists = 0, 'ALTER TABLE express_record ADD COLUMN proxy_employee_name VARCHAR(50) COMMENT ''代取员工姓名'' AFTER proxy_employee_id', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @exists := (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'express_db' AND TABLE_NAME = 'express_record' AND COLUMN_NAME = 'proxy_time');
SET @sql := IF(@exists = 0, 'ALTER TABLE express_record ADD COLUMN proxy_time DATETIME COMMENT ''代取时间'' AFTER proxy_employee_name', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ============================================
-- 操作日志表
-- ============================================
CREATE TABLE IF NOT EXISTS operation_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    operator_id BIGINT,
    operator_name VARCHAR(50),
    operation_type VARCHAR(50) NOT NULL COMMENT '操作类型',
    description VARCHAR(500) COMMENT '操作描述',
    target_id BIGINT COMMENT '操作目标ID',
    ip_address VARCHAR(50),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- ============================================
-- 系统配置表
-- ============================================
CREATE TABLE IF NOT EXISTS system_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    config_key VARCHAR(100) NOT NULL UNIQUE,
    config_value VARCHAR(500) NOT NULL,
    config_desc VARCHAR(255),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';

-- ============================================
-- 插入初始数据
-- ============================================
-- 清理重复的快递公司数据（保留ID最小的那条）
DELETE c1 FROM express_company c1
INNER JOIN express_company c2
WHERE c1.id > c2.id AND c1.name = c2.name;

-- 仅保留8个常用快递公司
INSERT IGNORE INTO express_company (name, code) VALUES
('顺丰速运', 'SF'),
('中通快递', 'ZTO'),
('圆通速递', 'YTO'),
('韵达快递', 'YD'),
('申通快递', 'STO'),
('极兔速递', 'JITU'),
('京东物流', 'JD'),
('邮政快递', 'EMS');

INSERT IGNORE INTO system_config (config_key, config_value, config_desc) VALUES
('timeout_days', '7', '超时提醒天数');

-- ============================================
-- 密码重置请求表（用户申请 → 管理员审批）
-- ============================================
CREATE TABLE IF NOT EXISTS password_reset_request (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    phone VARCHAR(20) NOT NULL COMMENT '申请重置的手机号',
    user_type VARCHAR(20) NOT NULL COMMENT 'STAFF/PICKUP_USER',
    reason VARCHAR(255) COMMENT '申请原因',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待处理/APPROVED已通过/REJECTED已拒绝',
    new_password VARCHAR(255) COMMENT '管理员设置的新密码（BCrypt加密）',
    admin_id BIGINT COMMENT '审批管理员ID',
    admin_name VARCHAR(50) COMMENT '审批管理员姓名',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_phone (phone),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='密码重置请求表';