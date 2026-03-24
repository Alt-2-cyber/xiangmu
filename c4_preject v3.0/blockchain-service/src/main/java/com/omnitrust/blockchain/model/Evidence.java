package com.omnitrust.blockchain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 证据数据
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Evidence {

    /**
     * 事件 ID
     */
    private String eventId;

    /**
     * 证据哈希
     */
    private String hash;

    /**
     * 证据类型
     */
    private EvidenceType type;

    /**
     * 关联 ID（如策略 ID）
     */
    private String refId;

    /**
     * 时间戳
     */
    private Instant timestamp;

    /**
     * 元数据
     */
    private String metadata;

    /**
     * 交易 ID
     */
    private String txId;

    /**
     * 区块号
     */
    private Long blockNumber;
}
