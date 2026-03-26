package com.omnitrust.policy.opa;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.omnitrust.policy.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * OPA 集成服务
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class OPAService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${opa.enabled:false}")
    private boolean opaEnabled;

    @Value("${opa.url:http://localhost:8181}")
    private String opaUrl;

    @Value("${opa.policy-package:security}")
    private String policyPackage;

    @Value("${opa.sync-timeout:3000}")
    private int syncTimeout;

    /**
     * 同步策略到 OPA
     */
    public boolean syncPolicy(Policy policy) {
        try {
            String regoPolicy = convertToRego(policy);
            String policyId = "policy_" + policy.getId().replace("-", "_");

            // OPA REST API
            String url = opaUrl + "/v1/policies/" + policyId;

            Map<String, Object> request = new HashMap<>();
            request.put("rego", regoPolicy);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.PUT, entity, String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("Policy synced to OPA: id={}, policyId={}", 
                        policy.getId(), policyId);
                return true;
            } else {
                log.error("Failed to sync policy to OPA: id={}, status={}", 
                        policy.getId(), response.getStatusCode());
                return false;
            }
        } catch (Exception e) {
            log.error("Error syncing policy to OPA: id={}", policy.getId(), e);
            return false;
        }
    }

    /**
     * 批量同步策略
     */
    public void syncPolicies(List<Policy> policies) {
        for (Policy policy : policies) {
            if (policy.getStatus() == PolicyStatus.ENABLED) {
                syncPolicy(policy);
            }
        }
    }

    /**
     * 删除 OPA 策略
     */
    public boolean deletePolicy(String policyId) {
        try {
            String opaPolicyId = "policy_" + policyId.replace("-", "_");
            String url = opaUrl + "/v1/policies/" + opaPolicyId;

            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.DELETE, null, String.class);

            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.error("Error deleting OPA policy: id={}", policyId, e);
            return false;
        }
    }

    /**
     * 决策评估
     */
    public DecisionResult evaluate(SecurityEvent event) {
        long startTime = System.currentTimeMillis();

        if (!opaEnabled) {
            return DecisionResult.builder()
                    .action(DecisionAction.ALLOW)
                    .reason("OPA disabled")
                    .durationMs(System.currentTimeMillis() - startTime)
                    .build();
        }

        try {
            // 构建输入
            Map<String, Object> input = buildInput(event);

            // 调用 OPA
            String url = opaUrl + "/v1/data/" + policyPackage + "/decision";

            Map<String, Object> request = new HashMap<>();
            request.put("input", input);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

            ResponseEntity<Map> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, Map.class);

            long duration = System.currentTimeMillis() - startTime;

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return parseDecisionResult(response.getBody(), duration);
            } else {
                return DecisionResult.builder()
                        .action(DecisionAction.ALLOW)
                        .reason("OPA evaluation failed")
                        .durationMs(duration)
                        .build();
            }
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("OPA evaluation error: eventId={}", event.getEventId(), e);

            return DecisionResult.builder()
                    .action(DecisionAction.ALLOW)
                    .reason("Error: " + e.getMessage())
                    .durationMs(duration)
                    .build();
        }
    }

    /**
     * 构建输入
     */
    private Map<String, Object> buildInput(SecurityEvent event) {
        Map<String, Object> input = new HashMap<>();
        input.put("event_id", event.getEventId());
        input.put("event_type", event.getEventType());
        input.put("source_ip", event.getSourceIp());
        input.put("source_id", event.getSourceId());
        input.put("user_id", event.getUserId());
        input.put("method", event.getMethod());
        input.put("uri", event.getUri());
        input.put("attack_type", event.getAttackType() != null ? event.getAttackType() : "normal");
        input.put("confidence", event.getConfidence() != null ? event.getConfidence() : 0.0);
        input.put("timestamp", event.getTimestamp() != null ? event.getTimestamp().toString() : null);

        if (event.getFeatures() != null) {
            input.put("features", event.getFeatures());
        }

        return input;
    }

    /**
     * 解析决策结果
     */
    @SuppressWarnings("unchecked")
    private DecisionResult parseDecisionResult(Map<String, Object> response, long duration) {
        try {
            Map<String, Object> result = (Map<String, Object>) response.get("result");

            if (result == null) {
                return DecisionResult.builder()
                        .action(DecisionAction.ALLOW)
                        .reason("No result from OPA")
                        .durationMs(duration)
                        .build();
            }

            String actionStr = (String) result.getOrDefault("action", "ALLOW");
            DecisionAction action = DecisionAction.valueOf(actionStr);

            return DecisionResult.builder()
                    .action(action)
                    .reason((String) result.get("reason"))
                    .matchedPolicyId((String) result.get("policy_id"))
                    .confidence((Double) result.get("confidence"))
                    .metadata((Map<String, Object>) result.get("metadata"))
                    .durationMs(duration)
                    .build();
        } catch (Exception e) {
            return DecisionResult.builder()
                    .action(DecisionAction.ALLOW)
                    .reason("Failed to parse OPA result")
                    .durationMs(duration)
                    .build();
        }
    }

    /**
     * 将策略转换为 Rego 格式
     */
    private String convertToRego(Policy policy) {
        StringBuilder rego = new StringBuilder();

        rego.append("package ").append(policyPackage).append("\n\n");

        try {
            Map<String, Object> content = objectMapper.readValue(
                    policy.getContent(), Map.class);

            switch (policy.getType()) {
                case BLACKLIST:
                    rego.append(buildBlacklistRego(content));
                    break;
                case WHITELIST:
                    rego.append(buildWhitelistRego(content));
                    break;
                case RATE_LIMIT:
                    rego.append(buildRateLimitRego(content));
                    break;
                case BLOCK:
                    rego.append(buildBlockRego(content));
                    break;
                case WAF:
                    rego.append(buildWafRego(content));
                    break;
                default:
                    rego.append(buildCustomRego(content));
            }
        } catch (Exception e) {
            log.error("Error converting policy to Rego: id={}", policy.getId(), e);
            rego.append("# Error converting policy\n");
        }

        return rego.toString();
    }

    /**
     * 构建黑名单 Rego
     */
    private String buildBlacklistRego(Map<String, Object> content) {
        StringBuilder sb = new StringBuilder();

        List<String> ips = (List<String>) content.get("ips");
        if (ips != null && !ips.isEmpty()) {
            sb.append("blacklist_ips = {\n");
            for (int i = 0; i < ips.size(); i++) {
                sb.append("    \"").append(ips.get(i)).append("\"");
                if (i < ips.size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("}\n\n");

            sb.append("deny[msg] {\n");
            sb.append("    input.source_ip in blacklist_ips\n");
            sb.append("    msg := \"IP in blacklist\"\n");
            sb.append("}\n");
        }

        return sb.toString();
    }

    /**
     * 构建白名单 Rego
     */
    private String buildWhitelistRego(Map<String, Object> content) {
        StringBuilder sb = new StringBuilder();

        List<String> ips = (List<String>) content.get("ips");
        if (ips != null && !ips.isEmpty()) {
            sb.append("whitelist_ips = {\n");
            for (int i = 0; i < ips.size(); i++) {
                sb.append("    \"").append(ips.get(i)).append("\"");
                if (i < ips.size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("}\n\n");

            sb.append("allow {\n");
            sb.append("    input.source_ip in whitelist_ips\n");
            sb.append("}\n");
        }

        return sb.toString();
    }

    /**
     * 构建限流 Rego
     */
    private String buildRateLimitRego(Map<String, Object> content) {
        StringBuilder sb = new StringBuilder();

        Integer limit = (Integer) content.getOrDefault("limit", 100);
        Integer window = (Integer) content.getOrDefault("window_seconds", 60);

        sb.append("rate_limit = ").append(limit).append("\n");
        sb.append("rate_window = ").append(window).append("\n\n");

        sb.append("deny[msg] {\n");
        sb.append("    rate_exceeded[input.source_ip]\n");
        sb.append("    msg := \"Rate limit exceeded\"\n");
        sb.append("}\n");

        return sb.toString();
    }

    /**
     * 构建阻断 Rego
     */
    private String buildBlockRego(Map<String, Object> content) {
        StringBuilder sb = new StringBuilder();

        String pattern = (String) content.get("pattern");
        if (pattern != null) {
            sb.append("block_pattern = \"").append(pattern).append("\"\n\n");

            sb.append("deny[msg] {\n");
            sb.append("    contains(input.uri, block_pattern)\n");
            sb.append("    msg := \"Blocked pattern matched\"\n");
            sb.append("}\n");
        }

        return sb.toString();
    }

    /**
     * 构建 WAF Rego
     */
    private String buildWafRego(Map<String, Object> content) {
        StringBuilder sb = new StringBuilder();

        Double threshold = (Double) content.getOrDefault("confidence_threshold", 0.8);

        sb.append("waf_threshold = ").append(threshold).append("\n\n");

        sb.append("deny[msg] {\n");
        sb.append("    input.attack_type != \"normal\"\n");
        sb.append("    input.confidence >= waf_threshold\n");
        sb.append("    msg := sprintf(\"WAF: %s attack detected\", [input.attack_type])\n");
        sb.append("}\n");

        return sb.toString();
    }

    /**
     * 构建自定义 Rego
     */
    private String buildCustomRego(Map<String, Object> content) {
        String rego = (String) content.get("rego");
        return rego != null ? rego : "# Empty custom policy\n";
    }
}
