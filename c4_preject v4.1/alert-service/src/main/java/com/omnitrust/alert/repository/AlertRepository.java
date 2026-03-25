package com.omnitrust.alert.repository;

import com.omnitrust.alert.model.Alert;
import com.omnitrust.alert.model.AlertLevel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 告警数据访问层
 */
@Repository
public interface AlertRepository extends JpaRepository<Alert, String> {

    /**
     * 按级别查询告警
     */
    List<Alert> findByLevelOrderByCreatedAtDesc(AlertLevel level);

    /**
     * 查询最近的告警
     */
    List<Alert> findTop100ByOrderByCreatedAtDesc();

    /**
     * 统计指定级别的告警数量
     */
    long countByLevel(AlertLevel level);

    /**
     * 按聚合键查询最近一条
     */
    java.util.Optional<Alert> findFirstByAggregationKeyOrderByCreatedAtDesc(String aggregationKey);
}
