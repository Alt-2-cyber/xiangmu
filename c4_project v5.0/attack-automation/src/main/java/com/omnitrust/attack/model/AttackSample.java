package com.omnitrust.attack.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * 攻击样本
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttackSample {

    /**
     * 样本 ID
     */
    private String sampleId;

    /**
     * 攻击类型
     */
    private AttackType attackType;

    /**
     * 样本内容
     */
    private String payload;

    /**
     * 变异策略
     */
    private String mutationStrategy;

    /**
     * 目标端点
     */
    private String targetEndpoint;

    /**
     * HTTP 方法
     */
    private String method;

    /**
     * 请求头
     */
    private Map<String, String> headers;

    /**
     * 请求参数
     */
    private Map<String, String> parameters;

    /**
     * 预期结果
     */
    private String expectedResult;

    /**
     * 创建时间
     */
    private Instant createdAt;

    /**
     * 标签
     */
    private List<String> tags;
}
