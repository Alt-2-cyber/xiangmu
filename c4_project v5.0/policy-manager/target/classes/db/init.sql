-- Policy Manager 数据库初始化

-- 创建数据库
CREATE DATABASE IF NOT EXISTS policy_db;

-- 使用数据库
\c policy_db;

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
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    tags TEXT,
    metadata TEXT
);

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
    FOREIGN KEY (policy_id) REFERENCES policies(id) ON DELETE CASCADE
);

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
    blockchain_status VARCHAR(20) DEFAULT 'PENDING'
);

-- 创建索引
CREATE INDEX idx_policies_type ON policies(type);
CREATE INDEX idx_policies_status ON policies(status);
CREATE INDEX idx_policies_name ON policies(name);
CREATE INDEX idx_policy_versions_policy_id ON policy_versions(policy_id);
CREATE INDEX idx_audit_logs_policy_id ON audit_logs(policy_id);
CREATE INDEX idx_audit_logs_user_id ON audit_logs(user_id);
CREATE INDEX idx_audit_logs_created_at ON audit_logs(created_at);

-- 插入示例策略
INSERT INTO policies (id, name, description, type, content, status, version, priority, created_by)
VALUES 
    ('policy-1', 'blacklist-policy', 'IP 黑名单策略', 'BLACKLIST', 
     '{"ips": ["192.168.1.100", "10.0.0.50"]}', 'ENABLED', 1, 100, 'admin'),
    ('policy-2', 'waf-policy', 'WAF 攻击检测策略', 'WAF', 
     '{"confidence_threshold": 0.8}', 'ENABLED', 1, 90, 'admin'),
    ('policy-3', 'rate-limit-policy', '限流策略', 'RATE_LIMIT', 
     '{"limit": 100, "window_seconds": 60}', 'ENABLED', 1, 80, 'admin');
