package com.omnitrust.policy.model;

/**
 * 决策动作
 */
public enum DecisionAction {
    /**
     * 允许
     */
    ALLOW,

    /**
     * 阻断
     */
    BLOCK,

    /**
     * 沙箱模式（观察）
     */
    SANDBOX
}
