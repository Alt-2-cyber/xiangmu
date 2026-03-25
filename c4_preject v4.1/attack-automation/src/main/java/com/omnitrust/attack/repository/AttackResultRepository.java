package com.omnitrust.attack.repository;

import com.omnitrust.attack.entity.AttackResultEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttackResultRepository extends JpaRepository<AttackResultEntity, String> {
    List<AttackResultEntity> findByReportIdOrderByTimestampDesc(String reportId);
}
