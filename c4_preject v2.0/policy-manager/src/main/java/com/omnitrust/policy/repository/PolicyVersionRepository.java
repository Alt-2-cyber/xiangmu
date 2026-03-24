package com.omnitrust.policy.repository;

import com.omnitrust.policy.model.PolicyVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 策略版本 Repository
 */
@Repository
public interface PolicyVersionRepository extends JpaRepository<PolicyVersion, String> {

    /**
     * 按策略 ID 查询所有版本
     */
    List<PolicyVersion> findByPolicyIdOrderByVersionDesc(String policyId);

    /**
     * 按策略 ID 和版本号查询
     */
    Optional<PolicyVersion> findByPolicyIdAndVersion(String policyId, Integer version);

    /**
     * 查询最新版本
     */
    @Query("SELECT pv FROM PolicyVersion pv WHERE pv.policyId = :policyId ORDER BY pv.version DESC LIMIT 1")
    Optional<PolicyVersion> findLatestVersion(String policyId);

    /**
     * 统计版本数量
     */
    long countByPolicyId(String policyId);
}
