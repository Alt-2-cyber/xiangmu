package com.omnitrust.policy.repository;

import com.omnitrust.policy.model.Policy;
import com.omnitrust.policy.model.PolicyStatus;
import com.omnitrust.policy.model.PolicyType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 策略 Repository
 */
@Repository
public interface PolicyRepository extends JpaRepository<Policy, String> {

    /**
     * 按类型查询
     */
    List<Policy> findByType(PolicyType type);

    /**
     * 按状态查询
     */
    List<Policy> findByStatus(PolicyStatus status);

    /**
     * 按类型和状态查询
     */
    List<Policy> findByTypeAndStatus(PolicyType type, PolicyStatus status);

    /**
     * 按名称查询
     */
    Optional<Policy> findByName(String name);

    /**
     * 按创建者查询
     */
    List<Policy> findByCreatedBy(String createdBy);

    /**
     * 查询启用的策略（按优先级排序）
     */
    @Query("SELECT p FROM Policy p WHERE p.status = :status ORDER BY p.priority DESC")
    List<Policy> findEnabledPoliciesOrderByPriority(PolicyStatus status);

    /**
     * 分页查询
     */
    Page<Policy> findByStatus(PolicyStatus status, Pageable pageable);

    /**
     * 按标签查询
     */
    @Query("SELECT p FROM Policy p WHERE p.tags LIKE %:tag%")
    List<Policy> findByTag(String tag);

    /**
     * 统计各类型策略数量
     */
    @Query("SELECT p.type, COUNT(p) FROM Policy p GROUP BY p.type")
    List<Object[]> countByType();
}
