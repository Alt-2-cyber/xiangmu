package com.omnitrust.attack.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 样本执行结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SampleResult {

    /**
     * 样本 ID
     */
    private String sampleId;

    /**
     * 执行状态
     */
    private ExecutionStatus status;

    /**
     * 是否被拦截
     */
    private boolean blocked;

    /**
     * 是否绕过
     */
    private boolean bypassed;

    /**
     * 响应时间（毫秒）
     */
    private long responseTimeMs;

    /**
     * HTTP 状态码
     */
    private int httpStatusCode;

    /**
     * 响应内容
     */
    private String responseContent;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 检测到的攻击类型
     */
    private String detectedAttackType;

    /**
     * 置信度
     */
    private double confidence;
}
