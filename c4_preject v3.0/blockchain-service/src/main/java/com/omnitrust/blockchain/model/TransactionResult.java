package com.omnitrust.blockchain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 交易结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionResult {

    /**
     * 交易 ID
     */
    private String txId;

    /**
     * 区块号
     */
    private Long blockNumber;

    /**
     * 状态
     */
    private TransactionStatus status;

    /**
     * 消息
     */
    private String message;

    /**
     * 时间戳
     */
    private Long timestamp;
}
