package com.omnitrust.policy.model;

/**
 * 策略类型
 */
public enum PolicyType {
    /**
     * 黑名单
     */
    BLACKLIST,

    /**
     * 白名单
     */
    WHITELIST,

    /**
     * 限流规则
     */
    RATE_LIMIT,

    /**
     * 阻断规则
     */
    BLOCK,

    /**
     * WAF 规则
     */
    WAF,

    /**
     * 自定义规则
     */
    CUSTOM
}
