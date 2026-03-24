package com.omnitrust.policy.repository;

import com.omnitrust.policy.model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 审计日志 Repository
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, String> {

    /**
     * 按策略 ID 查询
     */
    List<AuditLog> findByPolicyIdOrderByCreatedAtDesc(String policyId);

    /**
     * 按用户 ID 查询
     */
    List<AuditLog> findByUserIdOrderByCreatedAtDesc(String userId);

    /**
     * 按时间范围查询
     */
    List<AuditLog> findByCreatedAtBetweenOrderByCreatedAtDesc(
            LocalDateTime start, LocalDateTime end);

    /**
     * 分页查询
     */
    Page<AuditLog> findByPolicyId(String policyId, Pageable pageable);

    /**
     * 按策略 ID 和时间范围查询
     */
    List<AuditLog> findByPolicyIdAndCreatedAtBetweenOrderByCreatedAtDesc(
            String policyId, LocalDateTime start, LocalDateTime end);
}
