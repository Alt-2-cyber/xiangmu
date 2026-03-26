package com.omnitrust.blockchain.model;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.util.Locale;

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
    SYSTEM_CONFIG;

    @JsonCreator
    public static EvidenceType from(String value) {
        if (value == null || value.isBlank()) {
            return SECURITY_EVENT;
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if ("ATTACK_LOG".equals(normalized)) {
            return SECURITY_EVENT;
        }

        return EvidenceType.valueOf(normalized);
    }
}
