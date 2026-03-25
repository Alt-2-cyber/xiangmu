package com.omnitrust.policy.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.omnitrust.policy.model.*;
import com.omnitrust.policy.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * 审计服务
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Value("${blockchain.enabled:false}")
    private boolean blockchainEnabled;

    @Value("${blockchain.service-url:http://localhost:8083}")
    private String blockchainServiceUrl;

    /**
     * 记录审计日志
     */
    public void log(AuditAction action, Policy policy, String oldValue, String userId) {
        AuditLog auditLog = AuditLog.builder()
                .action(action)
                .policyId(policy != null ? policy.getId() : null)
                .policyName(policy != null ? policy.getName() : null)
                .userId(userId)
                .oldValue(oldValue)
                .newValue(policy != null ? toJson(policy) : null)
                .description(buildDescription(action, policy))
                .build();

        auditLogRepository.save(auditLog);

        // 异步上链
        if (blockchainEnabled) {
            submitToBlockchain(auditLog);
        }

        log.info("Audit log created: action={}, policyId={}", action, 
                policy != null ? policy.getId() : null);
    }

    /**
     * 构建描述
     */
    private String buildDescription(AuditAction action, Policy policy) {
        if (policy == null) {
            return action.name();
        }
        return String.format("%s policy: %s (type: %s)", 
                action, policy.getName(), policy.getType());
    }

    /**
     * 提交到区块链
     */
    @Async
    protected void submitToBlockchain(AuditLog auditLog) {
        try {
            Map<String, Object> request = new HashMap<>();
            request.put("auditLogId", auditLog.getId());
            request.put("action", auditLog.getAction().name());
            request.put("policyId", auditLog.getPolicyId());
            request.put("userId", auditLog.getUserId());
            request.put("timestamp", auditLog.getCreatedAt().toString());

            String url = blockchainServiceUrl + "/api/v1/blockchain/audit";
            Map<String, Object> response = restTemplate.postForObject(url, request, Map.class);

            if (response != null && response.containsKey("txHash")) {
                auditLog.setBlockchainTxHash((String) response.get("txHash"));
                auditLog.setBlockchainStatus(BlockchainStatus.SUBMITTED);
                auditLogRepository.save(auditLog);

                log.info("Audit log submitted to blockchain: id={}, txHash={}", 
                        auditLog.getId(), auditLog.getBlockchainTxHash());
            }
        } catch (Exception e) {
            log.error("Failed to submit audit log to blockchain: id={}", 
                    auditLog.getId(), e);
            auditLog.setBlockchainStatus(BlockchainStatus.FAILED);
            auditLogRepository.save(auditLog);
        }
    }

    /**
     * 转换为 JSON
     */
    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
