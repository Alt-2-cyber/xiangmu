package com.omnitrust.blockchain.controller;

import com.omnitrust.blockchain.common.ApiResponse;
import com.omnitrust.blockchain.model.*;
import com.omnitrust.blockchain.service.BlockchainService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Blockchain", description = "区块链服务接口")
@Slf4j
@RequiredArgsConstructor
public class BlockchainController {

    private final BlockchainService blockchainService;

    @PostMapping("/evidence")
    @Operation(summary = "提交证据", description = "将证据哈希提交到区块链")
    public ResponseEntity<ApiResponse<TransactionResult>> submitEvidence(
            @Valid @RequestBody Evidence evidence) {
        log.info("Submitting evidence: eventId={}, type={}",
                evidence.getEventId(), evidence.getType());

        if (evidence.getTimestamp() == null) {
            evidence.setTimestamp(Instant.now());
        }

        TransactionResult result = blockchainService.submitEvidence(evidence);

        if (result.getStatus() == TransactionStatus.SUCCESS) {
            return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(result));
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiResponse.error(500, "submit failed"));
        }
    }

    @PostMapping("/evidence/batch")
    @Operation(summary = "批量提交证据")
    public ResponseEntity<ApiResponse<List<TransactionResult>>> submitBatch(
            @Valid @RequestBody List<Evidence> evidences) {
        log.info("Batch submitting {} evidences", evidences.size());

        List<TransactionResult> results = blockchainService.submitBatch(evidences);

        return ResponseEntity.ok(ApiResponse.ok(results));
    }

    @GetMapping("/evidence/{eventId}")
    @Operation(summary = "查询证据", description = "根据事件 ID 查询链上证据")
    public ResponseEntity<ApiResponse<EvidenceView>> queryEvidence(@PathVariable String eventId) {
        log.info("Querying evidence: eventId={}", eventId);

        Optional<Evidence> evidence = blockchainService.queryEvidence(eventId);

        return evidence
                .map(e -> ResponseEntity.ok(ApiResponse.ok(EvidenceView.builder()
                        .id(e.getEventId())
                        .eventId(e.getEventId())
                        .hash(e.getHash())
                        .txId(e.getTxId())
                        .blockNumber(e.getBlockNumber())
                        .verified(e.getHash() != null && blockchainService.verifyEvidence(e.getHash()))
                        .timestamp(e.getTimestamp() == null ? "" : e.getTimestamp().toString())
                        .type(e.getType() == null ? "" : e.getType().name())
                        .build())))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/transactions/{txId}")
    @Operation(summary = "查询交易", description = "根据交易 ID 查询交易信息")
    public ResponseEntity<ApiResponse<TransactionResult>> queryTransaction(@PathVariable String txId) {
        log.info("Querying transaction: txId={}", txId);

        Optional<TransactionResult> result = blockchainService.queryTransaction(txId);

        return result
                .map(r -> ResponseEntity.ok(ApiResponse.ok(r)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/evidence/verify")
    @Operation(summary = "验证证据", description = "验证证据哈希是否存在于链上")
    public ResponseEntity<ApiResponse<Map<String, Object>>> verifyEvidence(
            @RequestParam String hash) {
        log.info("Verifying evidence: hash={}", hash);

        boolean exists = blockchainService.verifyEvidence(hash);

        Map<String, Object> result = Map.of(
                "hash", hash,
                "exists", exists,
                "verified", exists
        );

        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @GetMapping("/evidence")
    @Operation(summary = "查询所有证据")
    public ResponseEntity<ApiResponse<Map<String, Object>>> queryAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(blockchainService.queryAllPage(page, size)));
    }

    @GetMapping("/evidence/type/{type}")
    @Operation(summary = "按类型查询证据")
    public ResponseEntity<ApiResponse<List<Evidence>>> queryByType(@PathVariable String type) {
        EvidenceType evidenceType = EvidenceType.from(type);
        List<Evidence> evidences = blockchainService.queryByType(evidenceType);
        return ResponseEntity.ok(ApiResponse.ok(evidences));
    }

    @GetMapping("/statistics")
    @Operation(summary = "获取统计信息")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStatistics() {
        Map<String, Object> stats = blockchainService.getStatistics();
        return ResponseEntity.ok(ApiResponse.ok(stats));
    }

    @PostMapping("/audit")
    @Operation(summary = "提交审计日志", description = "将审计日志哈希上链")
    public ResponseEntity<ApiResponse<TransactionResult>> submitAuditLog(
            @RequestBody Map<String, Object> auditLog) {
        log.info("Submitting audit log: auditLogId={}", auditLog.get("auditLogId"));

        Evidence evidence = Evidence.builder()
                .eventId((String) auditLog.get("auditLogId"))
                .type(EvidenceType.AUDIT_LOG)
                .refId((String) auditLog.get("policyId"))
                .timestamp(Instant.now())
                .metadata(auditLog.toString())
                .build();

        TransactionResult result = blockchainService.submitEvidence(evidence);

        return ResponseEntity.ok(ApiResponse.ok(result));
    }
}
