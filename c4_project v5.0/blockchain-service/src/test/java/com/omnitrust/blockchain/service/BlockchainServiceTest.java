package com.omnitrust.blockchain.service;

import com.omnitrust.blockchain.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BlockchainService 单元测试
 */
class BlockchainServiceTest {

    private BlockchainService blockchainService;

    @BeforeEach
    void setUp() {
        blockchainService = new BlockchainService();
        ReflectionTestUtils.setField(blockchainService, "blockchainEnabled", true);
        ReflectionTestUtils.setField(blockchainService, "channelName", "test-channel");
        ReflectionTestUtils.setField(blockchainService, "chaincodeName", "evidence");
    }

    @Test
    @DisplayName("提交证据 - 成功")
    void testSubmitEvidence() {
        // 准备数据
        Evidence evidence = Evidence.builder()
                .eventId("event-001")
                .type(EvidenceType.AUDIT_LOG)
                .refId("policy-001")
                .timestamp(Instant.now())
                .build();

        // 执行
        TransactionResult result = blockchainService.submitEvidence(evidence);

        // 验证
        assertNotNull(result);
        assertEquals(TransactionStatus.SUCCESS, result.getStatus());
        assertNotNull(result.getTxId());
        assertNotNull(result.getBlockNumber());
    }

    @Test
    @DisplayName("查询证据 - 成功")
    void testQueryEvidence() {
        // 准备数据
        Evidence evidence = Evidence.builder()
                .eventId("event-002")
                .type(EvidenceType.POLICY_CHANGE)
                .refId("policy-002")
                .timestamp(Instant.now())
                .build();

        blockchainService.submitEvidence(evidence);

        // 执行
        Optional<Evidence> result = blockchainService.queryEvidence("event-002");

        // 验证
        assertTrue(result.isPresent());
        assertEquals("event-002", result.get().getEventId());
        assertEquals(EvidenceType.POLICY_CHANGE, result.get().getType());
    }

    @Test
    @DisplayName("查询证据 - 不存在")
    void testQueryEvidenceNotFound() {
        // 执行
        Optional<Evidence> result = blockchainService.queryEvidence("non-existent");

        // 验证
        assertFalse(result.isPresent());
    }

    @Test
    @DisplayName("验证证据 - 存在")
    void testVerifyEvidenceExists() {
        // 准备数据
        Evidence evidence = Evidence.builder()
                .eventId("event-003")
                .hash("test-hash-123")
                .type(EvidenceType.SECURITY_EVENT)
                .timestamp(Instant.now())
                .build();

        blockchainService.submitEvidence(evidence);

        // 执行
        boolean exists = blockchainService.verifyEvidence("test-hash-123");

        // 验证
        assertTrue(exists);
    }

    @Test
    @DisplayName("验证证据 - 不存在")
    void testVerifyEvidenceNotExists() {
        // 执行
        boolean exists = blockchainService.verifyEvidence("non-existent-hash");

        // 验证
        assertFalse(exists);
    }

    @Test
    @DisplayName("批量提交证据")
    void testSubmitBatch() {
        // 准备数据
        List<Evidence> evidences = List.of(
                Evidence.builder()
                        .eventId("batch-001")
                        .type(EvidenceType.AUDIT_LOG)
                        .timestamp(Instant.now())
                        .build(),
                Evidence.builder()
                        .eventId("batch-002")
                        .type(EvidenceType.AUDIT_LOG)
                        .timestamp(Instant.now())
                        .build()
        );

        // 执行
        List<TransactionResult> results = blockchainService.submitBatch(evidences);

        // 验证
        assertEquals(2, results.size());
        assertTrue(results.stream().allMatch(r -> r.getStatus() == TransactionStatus.SUCCESS));
    }

    @Test
    @DisplayName("按类型查询")
    void testQueryByType() {
        // 准备数据
        Evidence evidence1 = Evidence.builder()
                .eventId("type-001")
                .type(EvidenceType.POLICY_CHANGE)
                .timestamp(Instant.now())
                .build();

        Evidence evidence2 = Evidence.builder()
                .eventId("type-002")
                .type(EvidenceType.AUDIT_LOG)
                .timestamp(Instant.now())
                .build();

        blockchainService.submitEvidence(evidence1);
        blockchainService.submitEvidence(evidence2);

        // 执行
        List<Evidence> results = blockchainService.queryByType(EvidenceType.POLICY_CHANGE);

        // 验证
        assertFalse(results.isEmpty());
        assertTrue(results.stream().allMatch(e -> e.getType() == EvidenceType.POLICY_CHANGE));
    }

    @Test
    @DisplayName("获取统计信息")
    void testGetStatistics() {
        // 准备数据
        Evidence evidence = Evidence.builder()
                .eventId("stats-001")
                .type(EvidenceType.AUDIT_LOG)
                .timestamp(Instant.now())
                .build();

        blockchainService.submitEvidence(evidence);

        // 执行
        var stats = blockchainService.getStatistics();

        // 验证
        assertNotNull(stats);
        assertTrue((Long) stats.get("totalEvidences") > 0);
        assertTrue((Boolean) stats.get("blockchainEnabled"));
    }

    @Test
    @DisplayName("禁用区块链")
    void testBlockchainDisabled() {
        // 准备
        ReflectionTestUtils.setField(blockchainService, "blockchainEnabled", false);

        Evidence evidence = Evidence.builder()
                .eventId("disabled-001")
                .type(EvidenceType.AUDIT_LOG)
                .timestamp(Instant.now())
                .build();

        // 执行
        TransactionResult result = blockchainService.submitEvidence(evidence);

        // 验证
        assertEquals(TransactionStatus.FAILED, result.getStatus());
    }
}
