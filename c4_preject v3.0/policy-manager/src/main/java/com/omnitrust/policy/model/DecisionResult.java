package com.omnitrust.policy.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 决策结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DecisionResult {

    /**
     * 决策动作
     */
    private DecisionAction action;

    /**
     * 决策原因
     */
    private String reason;

    /**
     * 匹配的策略 ID
     */
    private String matchedPolicyId;

    /**
     * 置信度
     */
    private Double confidence;

    /**
     * 额外信息
     */
    private Map<String, Object> metadata;

    /**
     * 决策耗时（毫秒）
     */
    private Long durationMs;
}
