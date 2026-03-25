package com.omnitrust.blockchain.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.omnitrust.blockchain.model.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 区块链服务
 * 
 * 注意：这是简化实现，使用内存模拟区块链
 * 生产环境应使用真实的 Hyperledger Fabric SDK
 */
@Service
@Slf4j
public class BlockchainService {

    @Value("${blockchain.enabled:true}")
    private boolean blockchainEnabled;

    @Value("${blockchain.channel-name:omnitrust-channel}")
    private String channelName;

    @Value("${blockchain.chaincode-name:evidence}")
    private String chaincodeName;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // 模拟区块链存储（生产环境应使用真实 Fabric）
    private final Map<String, Evidence> evidenceStore = new ConcurrentHashMap<>();
    private final Map<String, TransactionResult> txStore = new ConcurrentHashMap<>();

    /**
     * 提交证据到区块链
     */
    public TransactionResult submitEvidence(Evidence evidence) {
        if (!blockchainEnabled) {
            log.warn("Blockchain is disabled, skipping submission");
            return TransactionResult.builder()
                    .status(TransactionStatus.FAILED)
                    .message("Blockchain is disabled")
                    .timestamp(System.currentTimeMillis())
                    .build();
        }

        try {
            long startTime = System.currentTimeMillis();

            // 生成交易 ID
            String txId = generateTxId();

            // 计算哈希（如果未提供）
            if (evidence.getHash() == null || evidence.getHash().isEmpty()) {
                evidence.setHash(calculateHash(evidence));
            }

            // 模拟区块号
            long blockNumber = evidenceStore.size() + 1;

            // 存储证据
            evidence.setTxId(txId);
            evidence.setBlockNumber(blockNumber);
            evidenceStore.put(evidence.getEventId(), evidence);

            // 记录交易
            TransactionResult result = TransactionResult.builder()
                    .txId(txId)
                    .blockNumber(blockNumber)
                    .status(TransactionStatus.SUCCESS)
                    .message("Evidence submitted successfully")
                    .timestamp(System.currentTimeMillis())
                    .build();

            txStore.put(txId, result);

            long duration = System.currentTimeMillis() - startTime;
            log.info("Evidence submitted: eventId={}, txId={}, blockNumber={}, duration={}ms",
                    evidence.getEventId(), txId, blockNumber, duration);

            return result;

        } catch (Exception e) {
            log.error("Failed to submit evidence: eventId={}", evidence.getEventId(), e);
            return TransactionResult.builder()
                    .status(TransactionStatus.FAILED)
                    .message("Error: " + e.getMessage())
                    .timestamp(System.currentTimeMillis())
                    .build();
        }
    }

    /**
     * 查询证据
     */
    public Optional<Evidence> queryEvidence(String eventId) {
        if (!blockchainEnabled) {
            return Optional.empty();
        }

        Evidence evidence = evidenceStore.get(eventId);
        return Optional.ofNullable(evidence);
    }

    /**
     * 根据交易 ID 查询
     */
    public Optional<TransactionResult> queryTransaction(String txId) {
        if (!blockchainEnabled) {
            return Optional.empty();
        }

        return Optional.ofNullable(txStore.get(txId));
    }

    /**
     * 验证证据是否存在
     */
    public boolean verifyEvidence(String hash) {
        if (!blockchainEnabled) {
            return false;
        }

        return evidenceStore.values().stream()
                .anyMatch(e -> hash.equals(e.getHash()));
    }

    /**
     * 批量提交证据
     */
    public List<TransactionResult> submitBatch(List<Evidence> evidences) {
        List<TransactionResult> results = new ArrayList<>();

        for (Evidence evidence : evidences) {
            TransactionResult result = submitEvidence(evidence);
            results.add(result);
        }

        log.info("Batch submitted: count={}, success={}",
                evidences.size(),
                results.stream().filter(r -> r.getStatus() == TransactionStatus.SUCCESS).count());

        return results;
    }

    /**
     * 查询所有证据
     */
    public List<Evidence> queryAll() {
        return new ArrayList<>(evidenceStore.values());
    }

    public Map<String, Object> queryAllPage(int page, int size) {
        List<EvidenceView> all = evidenceStore.values().stream()
                .map(this::toView)
                .sorted(Comparator.comparing(EvidenceView::getTimestamp, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        int from = Math.max(0, page * size);
        int to = Math.min(all.size(), from + size);
        List<EvidenceView> content = from >= all.size() ? List.of() : all.subList(from, to);

        int total = all.size();
        int totalPages = size <= 0 ? 1 : (int) Math.ceil((double) total / size);

        return Map.of(
                "content", content,
                "totalElements", total,
                "totalPages", totalPages,
                "size", size,
                "number", page
        );
    }

    /**
     * 按类型查询
     */
    public List<Evidence> queryByType(EvidenceType type) {
        return evidenceStore.values().stream()
                .filter(e -> e.getType() == type)
                .toList();
    }

    /**
     * 生成交易 ID
     */
    private String generateTxId() {
        return "tx_" + UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 计算哈希
     */
    private String calculateHash(Evidence evidence) {
        try {
            String data = evidence.getEventId() + ":" +
                    evidence.getType() + ":" +
                    evidence.getRefId() + ":" +
                    evidence.getTimestamp();

            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(data.getBytes());

            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return UUID.randomUUID().toString();
        }
    }

    private EvidenceView toView(Evidence e) {
        return EvidenceView.builder()
                .id(e.getEventId())
                .eventId(e.getEventId())
                .hash(e.getHash())
                .txId(e.getTxId())
                .blockNumber(e.getBlockNumber())
                .verified(e.getHash() != null && verifyEvidence(e.getHash()))
                .timestamp(e.getTimestamp() == null ? "" : e.getTimestamp().toString())
                .type(e.getType() == null ? "" : e.getType().name())
                .build();
    }

    /**
     * 获取统计信息
     */
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalEvidences", evidenceStore.size());
        stats.put("totalTransactions", txStore.size());
        stats.put("blockchainEnabled", blockchainEnabled);
        stats.put("channelName", channelName);
        stats.put("chaincodeName", chaincodeName);
        return stats;
    }
}
