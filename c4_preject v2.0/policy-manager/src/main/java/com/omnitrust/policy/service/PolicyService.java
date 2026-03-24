package com.omnitrust.policy.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.omnitrust.policy.model.*;
import com.omnitrust.policy.repository.AuditLogRepository;
import com.omnitrust.policy.repository.PolicyRepository;
import com.omnitrust.policy.repository.PolicyVersionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.util.List;
import java.util.Optional;

/**
 * 策略管理服务
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class PolicyService {

    private final PolicyRepository policyRepository;
    private final PolicyVersionRepository policyVersionRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    /**
     * 查询所有策略
     */
    public List<Policy> findAll() {
        return policyRepository.findAll();
    }

    /**
     * 分页查询
     */
    public Page<Policy> findAll(Pageable pageable) {
        return policyRepository.findAll(pageable);
    }

    /**
     * 按 ID 查询
     */
    @Cacheable(value = "policies", key = "#id")
    public Optional<Policy> findById(String id) {
        return policyRepository.findById(id);
    }

    /**
     * 按名称查询
     */
    public Optional<Policy> findByName(String name) {
        return policyRepository.findByName(name);
    }

    /**
     * 按类型查询
     */
    public List<Policy> findByType(PolicyType type) {
        return policyRepository.findByType(type);
    }

    /**
     * 查询启用的策略
     */
    @Cacheable(value = "enabled-policies")
    public List<Policy> findEnabledPolicies() {
        return policyRepository.findEnabledPoliciesOrderByPriority(PolicyStatus.ENABLED);
    }

    /**
     * 创建策略
     */
    @Transactional
    @CacheEvict(value = "enabled-policies", allEntries = true)
    public Policy create(Policy policy, String userId) {
        // 设置创建者
        policy.setCreatedBy(userId);
        policy.setVersion(1);
        policy.setStatus(PolicyStatus.ENABLED);

        // 保存策略
        Policy saved = policyRepository.save(policy);

        // 保存版本历史
        saveVersion(saved, "Initial version", userId);

        // 记录审计日志
        auditService.log(AuditAction.CREATE, saved, null, userId);

        log.info("Policy created: id={}, name={}, type={}", 
                saved.getId(), saved.getName(), saved.getType());

        return saved;
    }

    /**
     * 更新策略
     */
    @Transactional
    @CacheEvict(value = {"policies", "enabled-policies"}, allEntries = true)
    public Policy update(String id, Policy updated, String userId) {
        Policy existing = policyRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Policy not found: " + id));

        // 保存旧值用于审计
        String oldValue = toJson(existing);

        // 更新字段
        existing.setName(updated.getName());
        existing.setDescription(updated.getDescription());
        existing.setContent(updated.getContent());
        existing.setPriority(updated.getPriority());
        existing.setTags(updated.getTags());
        existing.setMetadata(updated.getMetadata());
        existing.setUpdatedBy(userId);
        existing.setVersion(existing.getVersion() + 1);

        // 保存
        Policy saved = policyRepository.save(existing);

        // 保存版本历史
        saveVersion(saved, "Update", userId);

        // 记录审计日志
        auditService.log(AuditAction.UPDATE, saved, oldValue, userId);

        log.info("Policy updated: id={}, version={}", saved.getId(), saved.getVersion());

        return saved;
    }

    /**
     * 删除策略
     */
    @Transactional
    @CacheEvict(value = {"policies", "enabled-policies"}, allEntries = true)
    public void delete(String id, String userId) {
        Policy policy = policyRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Policy not found: " + id));

        // 记录审计日志
        auditService.log(AuditAction.DELETE, policy, null, userId);

        // 删除
        policyRepository.delete(policy);

        log.info("Policy deleted: id={}, name={}", id, policy.getName());
    }

    /**
     * 启用策略
     */
    @Transactional
    @CacheEvict(value = {"policies", "enabled-policies"}, allEntries = true)
    public Policy enable(String id, String userId) {
        Policy policy = policyRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Policy not found: " + id));

        policy.setStatus(PolicyStatus.ENABLED);
        policy.setUpdatedBy(userId);

        Policy saved = policyRepository.save(policy);

        auditService.log(AuditAction.ENABLE, saved, null, userId);

        log.info("Policy enabled: id={}", id);

        return saved;
    }

    /**
     * 禁用策略
     */
    @Transactional
    @CacheEvict(value = {"policies", "enabled-policies"}, allEntries = true)
    public Policy disable(String id, String userId) {
        Policy policy = policyRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Policy not found: " + id));

        policy.setStatus(PolicyStatus.DISABLED);
        policy.setUpdatedBy(userId);

        Policy saved = policyRepository.save(policy);

        auditService.log(AuditAction.DISABLE, saved, null, userId);

        log.info("Policy disabled: id={}", id);

        return saved;
    }

    /**
     * 回滚到指定版本
     */
    @Transactional
    @CacheEvict(value = {"policies", "enabled-policies"}, allEntries = true)
    public Policy rollback(String id, Integer targetVersion, String userId) {
        Policy policy = policyRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Policy not found: " + id));

        PolicyVersion version = policyVersionRepository
                .findByPolicyIdAndVersion(id, targetVersion)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Version not found: " + targetVersion));

        // 保存旧值
        String oldValue = toJson(policy);

        // 回滚内容
        policy.setContent(version.getContent());
        policy.setVersion(policy.getVersion() + 1);
        policy.setUpdatedBy(userId);

        Policy saved = policyRepository.save(policy);

        // 保存版本历史
        saveVersion(saved, "Rollback to version " + targetVersion, userId);

        // 记录审计日志
        auditService.log(AuditAction.ROLLBACK, saved, oldValue, userId);

        log.info("Policy rolled back: id={}, to version={}", id, targetVersion);

        return saved;
    }

    /**
     * 查询版本历史
     */
    public List<PolicyVersion> getVersionHistory(String policyId) {
        return policyVersionRepository.findByPolicyIdOrderByVersionDesc(policyId);
    }

    /**
     * 保存版本历史
     */
    private void saveVersion(Policy policy, String reason, String userId) {
        PolicyVersion version = PolicyVersion.builder()
                .policyId(policy.getId())
                .version(policy.getVersion())
                .content(policy.getContent())
                .changeReason(reason)
                .changedBy(userId)
                .checksum(calculateChecksum(policy.getContent()))
                .build();

        policyVersionRepository.save(version);
    }

    /**
     * 计算校验和
     */
    private String calculateChecksum(String content) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(content.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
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
