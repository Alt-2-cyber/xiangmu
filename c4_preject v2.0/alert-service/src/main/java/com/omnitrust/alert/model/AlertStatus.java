package com.omnitrust.alert.model;

/**
 * 告警状态
 */
public enum AlertStatus {
    /**
     * 新告警
     */
    NEW,

    /**
     * 已确认
     */
    ACKNOWLEDGED,

    /**
     * 已处理
     */
    RESOLVED,

    /**
     * 已忽略
     */
    IGNORED
}
