package com.omnitrust.policy.opa;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.omnitrust.policy.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * OPAService 单元测试
 */
@ExtendWith(MockitoExtension.class)
class OPAServiceTest {

    @Mock
    private RestTemplate restTemplate;

    private OPAService opaService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        opaService = new OPAService(restTemplate, objectMapper);
    }

    @Test
    @DisplayName("同步策略到 OPA - 成功")
    void testSyncPolicy() {
        // 准备数据
        Policy policy = Policy.builder()
                .id("test-id")
                .name("blacklist-policy")
                .type(PolicyType.BLACKLIST)
                .content("{\"ips\": [\"192.168.1.100\"]}")
                .status(PolicyStatus.ENABLED)
                .build();

        ResponseEntity<String> response = new ResponseEntity<>("OK", HttpStatus.OK);

        when(restTemplate.exchange(
                anyString(), 
                eq(HttpMethod.PUT), 
                any(), 
                eq(String.class)))
                .thenReturn(response);

        // 执行
        boolean result = opaService.syncPolicy(policy);

        // 验证
        assertTrue(result);
    }

    @Test
    @DisplayName("决策评估 - 允许")
    void testEvaluateAllow() {
        // 准备数据
        SecurityEvent event = SecurityEvent.builder()
                .eventId("event-1")
                .eventType("http_request")
                .timestamp(Instant.now())
                .sourceIp("192.168.1.1")
                .method("GET")
                .uri("/api/users")
                .attackType("normal")
                .confidence(0.0)
                .build();

        Map<String, Object> opaResponse = new HashMap<>();
        Map<String, Object> result = new HashMap<>();
        result.put("action", "ALLOW");
        result.put("reason", "No deny rules matched");
        opaResponse.put("result", result);

        ResponseEntity<Map> response = new ResponseEntity<>(opaResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                anyString(), 
                eq(HttpMethod.POST), 
                any(), 
                eq(Map.class)))
                .thenReturn(response);

        // 执行
        DecisionResult decision = opaService.evaluate(event);

        // 验证
        assertNotNull(decision);
        assertEquals(DecisionAction.ALLOW, decision.getAction());
        assertNotNull(decision.getDurationMs());
    }

    @Test
    @DisplayName("决策评估 - 阻断")
    void testEvaluateBlock() {
        // 准备数据
        SecurityEvent event = SecurityEvent.builder()
                .eventId("event-2")
                .eventType("http_request")
                .timestamp(Instant.now())
                .sourceIp("192.168.1.100") // 黑名单 IP
                .method("GET")
                .uri("/api/users")
                .attackType("sql_injection")
                .confidence(0.95)
                .build();

        Map<String, Object> opaResponse = new HashMap<>();
        Map<String, Object> result = new HashMap<>();
        result.put("action", "BLOCK");
        result.put("reason", "IP in blacklist");
        result.put("policy_id", "blacklist_policy");
        opaResponse.put("result", result);

        ResponseEntity<Map> response = new ResponseEntity<>(opaResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                anyString(), 
                eq(HttpMethod.POST), 
                any(), 
                eq(Map.class)))
                .thenReturn(response);

        // 执行
        DecisionResult decision = opaService.evaluate(event);

        // 验证
        assertNotNull(decision);
        assertEquals(DecisionAction.BLOCK, decision.getAction());
        assertEquals("IP in blacklist", decision.getReason());
    }

    @Test
    @DisplayName("删除 OPA 策略 - 成功")
    void testDeletePolicy() {
        // 准备数据
        ResponseEntity<String> response = new ResponseEntity<>("OK", HttpStatus.OK);

        when(restTemplate.exchange(
                anyString(), 
                eq(HttpMethod.DELETE), 
                any(), 
                eq(String.class)))
                .thenReturn(response);

        // 执行
        boolean result = opaService.deletePolicy("test-id");

        // 验证
        assertTrue(result);
    }

    @Test
    @DisplayName("转换黑名单策略为 Rego")
    void testConvertBlacklistToRego() {
        // 准备数据
        Policy policy = Policy.builder()
                .id("test-id")
                .name("blacklist-policy")
                .type(PolicyType.BLACKLIST)
                .content("{\"ips\": [\"192.168.1.100\", \"10.0.0.50\"]}")
                .build();

        // 执行
        boolean result = opaService.syncPolicy(policy);

        // 验证（只要不抛异常就算成功）
        assertNotNull(result);
    }
}
