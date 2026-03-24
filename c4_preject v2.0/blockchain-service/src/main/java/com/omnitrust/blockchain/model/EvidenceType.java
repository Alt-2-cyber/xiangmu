package com.omnitrust.blockchain.model;

/**
 * 证据类型
 */
public enum EvidenceType {
    /**
     * 策略变更
     */
    POLICY_CHANGE,

    /**
     * 审计日志
     */
    AUDIT_LOG,

    /**
     * 安全事件
     */
    SECURITY_EVENT,

    /**
     * 告警事件
     */
    ALERT_EVENT,

    /**
     * 系统配置
     */
    SYSTEM_CONFIG
}
