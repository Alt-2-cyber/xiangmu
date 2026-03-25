package com.omnitrust.policy.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.omnitrust.policy.model.*;
import com.omnitrust.policy.repository.AuditLogRepository;
import com.omnitrust.policy.repository.PolicyRepository;
import com.omnitrust.policy.repository.PolicyVersionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * PolicyService 单元测试
 */
@ExtendWith(MockitoExtension.class)
class PolicyServiceTest {

    @Mock
    private PolicyRepository policyRepository;

    @Mock
    private PolicyVersionRepository policyVersionRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private AuditService auditService;

    private PolicyService policyService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        policyService = new PolicyService(
                policyRepository, 
                policyVersionRepository, 
                auditLogRepository, 
                auditService, 
                objectMapper);
    }

    @Test
    @DisplayName("创建策略 - 成功")
    void testCreatePolicy() {
        // 准备数据
        Policy policy = Policy.builder()
                .name("test-policy")
                .type(PolicyType.BLACKLIST)
                .content("{\"ips\": [\"192.168.1.100\"]}")
                .build();

        Policy savedPolicy = Policy.builder()
                .id("test-id")
                .name("test-policy")
                .type(PolicyType.BLACKLIST)
                .content("{\"ips\": [\"192.168.1.100\"]}")
                .version(1)
                .status(PolicyStatus.ENABLED)
                .createdBy("user1")
                .build();

        when(policyRepository.save(any(Policy.class))).thenReturn(savedPolicy);

        // 执行
        Policy result = policyService.create(policy, "user1");

        // 验证
        assertNotNull(result);
        assertEquals("test-id", result.getId());
        assertEquals("test-policy", result.getName());
        assertEquals(PolicyType.BLACKLIST, result.getType());
        assertEquals(1, result.getVersion());
        assertEquals(PolicyStatus.ENABLED, result.getStatus());

        verify(policyRepository, times(1)).save(any(Policy.class));
    }

    @Test
    @DisplayName("查询策略 - 按 ID")
    void testFindById() {
        // 准备数据
        Policy policy = Policy.builder()
                .id("test-id")
                .name("test-policy")
                .type(PolicyType.BLACKLIST)
                .build();

        when(policyRepository.findById("test-id")).thenReturn(Optional.of(policy));

        // 执行
        Optional<Policy> result = policyService.findById("test-id");

        // 验证
        assertTrue(result.isPresent());
        assertEquals("test-id", result.get().getId());
        assertEquals("test-policy", result.get().getName());
    }

    @Test
    @DisplayName("更新策略 - 成功")
    void testUpdatePolicy() {
        // 准备数据
        Policy existing = Policy.builder()
                .id("test-id")
                .name("old-name")
                .type(PolicyType.BLACKLIST)
                .content("{\"ips\": [\"192.168.1.100\"]}")
                .version(1)
                .build();

        Policy updated = Policy.builder()
                .name("new-name")
                .type(PolicyType.BLACKLIST)
                .content("{\"ips\": [\"192.168.1.100\", \"10.0.0.50\"]}")
                .build();

        when(policyRepository.findById("test-id")).thenReturn(Optional.of(existing));
        when(policyRepository.save(any(Policy.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // 执行
        Policy result = policyService.update("test-id", updated, "user1");

        // 验证
        assertEquals("new-name", result.getName());
        assertEquals(2, result.getVersion());
        assertEquals("user1", result.getUpdatedBy());
    }

    @Test
    @DisplayName("删除策略 - 成功")
    void testDeletePolicy() {
        // 准备数据
        Policy policy = Policy.builder()
                .id("test-id")
                .name("test-policy")
                .type(PolicyType.BLACKLIST)
                .build();

        when(policyRepository.findById("test-id")).thenReturn(Optional.of(policy));
        doNothing().when(policyRepository).delete(any(Policy.class));

        // 执行
        policyService.delete("test-id", "user1");

        // 验证
        verify(policyRepository, times(1)).delete(any(Policy.class));
    }

    @Test
    @DisplayName("启用策略 - 成功")
    void testEnablePolicy() {
        // 准备数据
        Policy policy = Policy.builder()
                .id("test-id")
                .name("test-policy")
                .status(PolicyStatus.DISABLED)
                .build();

        when(policyRepository.findById("test-id")).thenReturn(Optional.of(policy));
        when(policyRepository.save(any(Policy.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // 执行
        Policy result = policyService.enable("test-id", "user1");

        // 验证
        assertEquals(PolicyStatus.ENABLED, result.getStatus());
    }

    @Test
    @DisplayName("禁用策略 - 成功")
    void testDisablePolicy() {
        // 准备数据
        Policy policy = Policy.builder()
                .id("test-id")
                .name("test-policy")
                .status(PolicyStatus.ENABLED)
                .build();

        when(policyRepository.findById("test-id")).thenReturn(Optional.of(policy));
        when(policyRepository.save(any(Policy.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // 执行
        Policy result = policyService.disable("test-id", "user1");

        // 验证
        assertEquals(PolicyStatus.DISABLED, result.getStatus());
    }
}
