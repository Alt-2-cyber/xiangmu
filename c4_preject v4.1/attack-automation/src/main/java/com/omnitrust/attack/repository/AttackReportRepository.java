package com.omnitrust.attack.repository;

import com.omnitrust.attack.entity.AttackReportEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttackReportRepository extends JpaRepository<AttackReportEntity, String> {
    Page<AttackReportEntity> findByStatusOrderByStartTimeDesc(String status, Pageable pageable);
    Page<AttackReportEntity> findAllByOrderByStartTimeDesc(Pageable pageable);
}
