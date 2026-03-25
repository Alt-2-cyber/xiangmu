package com.omnitrust.blockchain.model;

/**
 * 交易状态
 */
public enum TransactionStatus {
    /**
     * 成功
     */
    SUCCESS,

    /**
     * 失败
     */
    FAILED,

    /**
     * 待确认
     */
    PENDING,

    /**
     * 已验证
     */
    VALIDATED
}
