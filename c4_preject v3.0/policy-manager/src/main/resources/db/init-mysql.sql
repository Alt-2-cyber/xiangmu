-- Policy Manager 数据库初始化 (MySQL)

-- 创建数据库
CREATE DATABASE IF NOT EXISTS policy_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 使用数据库
USE policy_db;

-- 创建策略表
CREATE TABLE IF NOT EXISTS policies (
    id VARCHAR(36) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    type VARCHAR(50) NOT NULL,
    content TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
    version INTEGER NOT NULL DEFAULT 1,
    priority INTEGER DEFAULT 100,
    created_by VARCHAR(255) NOT NULL,
    updated_by VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    tags TEXT,
    metadata TEXT,
    INDEX idx_type (type),
    INDEX idx_status (status),
    INDEX idx_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 创建策略版本表
CREATE TABLE IF NOT EXISTS policy_versions (
    id VARCHAR(36) PRIMARY KEY,
    policy_id VARCHAR(36) NOT NULL,
    version INTEGER NOT NULL,
    content TEXT NOT NULL,
    change_reason TEXT,
    changed_by VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    checksum VARCHAR(64),
    FOREIGN KEY (policy_id) REFERENCES policies(id) ON DELETE CASCADE,
    INDEX idx_policy_id (policy_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 创建审计日志表
CREATE TABLE IF NOT EXISTS audit_logs (
    id VARCHAR(36) PRIMARY KEY,
    action VARCHAR(50) NOT NULL,
    policy_id VARCHAR(36),
    policy_name VARCHAR(255),
    user_id VARCHAR(255) NOT NULL,
    user_name VARCHAR(255),
    old_value TEXT,
    new_value TEXT,
    description TEXT,
    ip_address VARCHAR(50),
    user_agent TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    blockchain_tx_hash VARCHAR(100),
    blockchain_status VARCHAR(20) DEFAULT 'PENDING',
    INDEX idx_policy_id (policy_id),
    INDEX idx_user_id (user_id),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 插入示例策略
INSERT INTO policies (id, name, description, type, content, status, version, priority, created_by)
VALUES 
    ('policy-1', 'blacklist-policy', 'IP 黑名单策略', 'BLACKLIST', 
     '{"ips": ["192.168.1.100", "10.0.0.50"]}', 'ENABLED', 1, 100, 'admin'),
    ('policy-2', 'waf-policy', 'WAF 攻击检测策略', 'WAF', 
     '{"confidence_threshold": 0.8}', 'ENABLED', 1, 90, 'admin'),
    ('policy-3', 'rate-limit-policy', '限流策略', 'RATE_LIMIT', 
     '{"limit": 100, "window_seconds": 60}', 'ENABLED', 1, 80, 'admin')
ON DUPLICATE KEY UPDATE name=VALUES(name);
