package com.omnitrust.attack.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 蓝队分析结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlueTeamAnalysis {

    /**
     * 新发现的攻击模式
     */
    private List<String> newPatterns;

    /**
     * 需要更新的规则
     */
    private List<String> rulesToUpdate;

    /**
     * 绕过的样本
     */
    private List<String> bypassedSamples;

    /**
     * 特征提取结果
     */
    private Map<String, Object> extractedFeatures;

    /**
     * 建议的防御策略
     */
    private List<String> defenseRecommendations;

    /**
     * 是否需要模型重训练
     */
    private boolean needRetraining;

    /**
     * 分析得分
     */
    private double analysisScore;
}
