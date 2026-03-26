package com.omnitrust.attack.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * 演练报告
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttackReport {

    /**
     * 报告 ID
     */
    private String reportId;

    /**
     * 演练 ID
     */
    private String drillId;

    /**
     * 开始时间
     */
    private Instant startTime;

    /**
     * 结束时间
     */
    private Instant endTime;

    /**
     * 总样本数
     */
    private int totalSamples;

    /**
     * 成功攻击数
     */
    private int successfulAttacks;

    /**
     * 被拦截数
     */
    private int blockedAttacks;

    /**
     * 绕过数
     */
    private int bypassedAttacks;

    /**
     * 样本详情
     */
    private List<SampleResult> sampleResults;

    /**
     * 蓝队分析结果
     */
    private BlueTeamAnalysis blueTeamAnalysis;

    /**
     * 区块链交易 ID
     */
    private String blockchainTxId;

    /**
     * 元数据
     */
    private Map<String, Object> metadata;
}
