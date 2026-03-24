package com.omnitrust.policy.controller;

import com.omnitrust.policy.model.*;
import com.omnitrust.policy.opa.OPAService;
import com.omnitrust.policy.service.PolicyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 策略管理 Controller
 */
@RestController
@RequestMapping("/api/v1/policies")
@Tag(name = "Policy", description = "策略管理接口")
@Slf4j
@RequiredArgsConstructor
public class PolicyController {

    private final PolicyService policyService;
    private final OPAService opaService;

    /**
     * 查询所有策略
     */
    @GetMapping
    @Operation(summary = "查询所有策略", description = "获取所有策略列表")
    public ResponseEntity<List<Policy>> getAllPolicies() {
        List<Policy> policies = policyService.findAll();
        return ResponseEntity.ok(policies);
    }

    /**
     * 分页查询策略
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询策略")
    public ResponseEntity<Page<Policy>> getPoliciesPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Policy> policies = policyService.findAll(pageable);
        return ResponseEntity.ok(policies);
    }

    /**
     * 按 ID 查询策略
     */
    @GetMapping("/{id}")
    @Operation(summary = "按 ID 查询策略")
    public ResponseEntity<Policy> getPolicyById(@PathVariable String id) {
        return policyService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * 按类型查询策略
     */
    @GetMapping("/type/{type}")
    @Operation(summary = "按类型查询策略")
    public ResponseEntity<List<Policy>> getPoliciesByType(@PathVariable PolicyType type) {
        List<Policy> policies = policyService.findByType(type);
        return ResponseEntity.ok(policies);
    }

    /**
     * 创建策略
     */
    @PostMapping
    @Operation(summary = "创建策略", description = "创建新策略并同步到 OPA")
    public ResponseEntity<Policy> createPolicy(
            @Valid @RequestBody Policy policy,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId) {
        log.info("Creating policy: name={}, type={}", policy.getName(), policy.getType());

        Policy created = policyService.create(policy, userId);

        // 同步到 OPA
        boolean synced = opaService.syncPolicy(created);
        if (!synced) {
            log.warn("Failed to sync policy to OPA: id={}", created.getId());
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * 更新策略
     */
    @PutMapping("/{id}")
    @Operation(summary = "更新策略")
    public ResponseEntity<Policy> updatePolicy(
            @PathVariable String id,
            @Valid @RequestBody Policy policy,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId) {
        log.info("Updating policy: id={}", id);

        Policy updated = policyService.update(id, policy, userId);

        // 同步到 OPA
        opaService.syncPolicy(updated);

        return ResponseEntity.ok(updated);
    }

    /**
     * 删除策略
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除策略")
    public ResponseEntity<Void> deletePolicy(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId) {
        log.info("Deleting policy: id={}", id);

        // 从 OPA 删除
        opaService.deletePolicy(id);

        // 从数据库删除
        policyService.delete(id, userId);

        return ResponseEntity.noContent().build();
    }

    /**
     * 启用策略
     */
    @PostMapping("/{id}/enable")
    @Operation(summary = "启用策略")
    public ResponseEntity<Policy> enablePolicy(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId) {
        log.info("Enabling policy: id={}", id);

        Policy policy = policyService.enable(id, userId);

        // 同步到 OPA
        opaService.syncPolicy(policy);

        return ResponseEntity.ok(policy);
    }

    /**
     * 禁用策略
     */
    @PostMapping("/{id}/disable")
    @Operation(summary = "禁用策略")
    public ResponseEntity<Policy> disablePolicy(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId) {
        log.info("Disabling policy: id={}", id);

        Policy policy = policyService.disable(id, userId);

        // 从 OPA 删除
        opaService.deletePolicy(id);

        return ResponseEntity.ok(policy);
    }

    /**
     * 回滚策略
     */
    @PostMapping("/{id}/rollback/{version}")
    @Operation(summary = "回滚策略到指定版本")
    public ResponseEntity<Policy> rollbackPolicy(
            @PathVariable String id,
            @PathVariable Integer version,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId) {
        log.info("Rolling back policy: id={}, to version={}", id, version);

        Policy policy = policyService.rollback(id, version, userId);

        // 同步到 OPA
        opaService.syncPolicy(policy);

        return ResponseEntity.ok(policy);
    }

    /**
     * 查询版本历史
     */
    @GetMapping("/{id}/versions")
    @Operation(summary = "查询策略版本历史")
    public ResponseEntity<List<PolicyVersion>> getVersionHistory(@PathVariable String id) {
        List<PolicyVersion> versions = policyService.getVersionHistory(id);
        return ResponseEntity.ok(versions);
    }

    /**
     * 同步策略到 OPA
     */
    @PostMapping("/{id}/sync")
    @Operation(summary = "手动同步策略到 OPA")
    public ResponseEntity<Void> syncPolicy(@PathVariable String id) {
        var policyOpt = policyService.findById(id);
        if (policyOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        
        Policy policy = policyOpt.get();
        boolean synced = opaService.syncPolicy(policy);
        
        if (synced) {
            return ResponseEntity.ok().build();
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * 同步所有启用的策略到 OPA
     */
    @PostMapping("/sync-all")
    @Operation(summary = "同步所有启用的策略到 OPA")
    public ResponseEntity<Void> syncAllPolicies() {
        List<Policy> policies = policyService.findEnabledPolicies();
        opaService.syncPolicies(policies);
        return ResponseEntity.ok().build();
    }
}
