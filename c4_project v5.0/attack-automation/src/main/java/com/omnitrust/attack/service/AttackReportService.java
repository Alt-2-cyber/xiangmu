package com.omnitrust.attack.service;

import com.omnitrust.attack.entity.AttackReportEntity;
import com.omnitrust.attack.entity.AttackResultEntity;
import com.omnitrust.attack.repository.AttackReportRepository;
import com.omnitrust.attack.repository.AttackResultRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AttackReportService {

    private final AttackReportRepository reportRepository;
    private final AttackResultRepository resultRepository;

    public Map<String, Object> createReport(String name, String type) {
        LocalDateTime now = LocalDateTime.now();

        AttackReportEntity report = AttackReportEntity.builder()
                .name((name == null || name.isBlank()) ? ("演练-" + now) : name)
                .type((type == null || type.isBlank()) ? "comprehensive" : type)
                .status("running")
                .startTime(now)
                .endTime(null)
                .totalCount(10)
                .successCount(0)
                .failedCount(10)
                .blockedCount(10)
                .build();

        AttackReportEntity saved = reportRepository.save(report);

        AttackResultEntity sample = AttackResultEntity.builder()
                .reportId(saved.getId())
                .type(saved.getType())
                .target("/api/v1/test")
                .payload("' OR '1'='1")
                .success(false)
                .blocked(true)
                .responseTime(35)
                .timestamp(now)
                .build();

        resultRepository.save(sample);

        return Map.of("reportId", saved.getId());
    }

    public Map<String, Object> getReports(int page, int size, String status) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, size));
        Page<AttackReportEntity> reports = (status == null || status.isBlank())
                ? reportRepository.findAllByOrderByStartTimeDesc(pageable)
                : reportRepository.findByStatusOrderByStartTimeDesc(status, pageable);

        List<Map<String, Object>> content = reports.getContent().stream()
                .map(this::toView)
                .toList();

        return Map.of(
                "content", content,
                "totalElements", reports.getTotalElements(),
                "totalPages", reports.getTotalPages(),
                "size", reports.getSize(),
                "number", reports.getNumber()
        );
    }

    public Optional<Map<String, Object>> getReportDetail(String id) {
        return reportRepository.findById(id).map(this::toViewWithResults);
    }

    public boolean stop(String id) {
        Optional<AttackReportEntity> reportOpt = reportRepository.findById(id);
        if (reportOpt.isEmpty()) {
            return false;
        }
        AttackReportEntity report = reportOpt.get();
        report.setStatus("completed");
        report.setEndTime(LocalDateTime.now());
        reportRepository.save(report);
        return true;
    }

    public Optional<Map<String, Object>> getProgress(String id) {
        return reportRepository.findById(id).map(report -> {
            String status = report.getStatus();
            int progress = "completed".equals(status) ? 100 : 60;
            return Map.of(
                    "status", status,
                    "progress", progress,
                    "currentStep", "traffic-simulation"
            );
        });
    }

    private Map<String, Object> toView(AttackReportEntity r) {
        return Map.of(
                "id", r.getId(),
                "name", nvl(r.getName()),
                "type", nvl(r.getType()),
                "status", nvl(r.getStatus()),
                "startTime", format(r.getStartTime()),
                "endTime", format(r.getEndTime()),
                "summary", Map.of(
                        "total", nz(r.getTotalCount()),
                        "success", nz(r.getSuccessCount()),
                        "failed", nz(r.getFailedCount()),
                        "blocked", nz(r.getBlockedCount())
                )
        );
    }

    private Map<String, Object> toViewWithResults(AttackReportEntity r) {
        List<Map<String, Object>> results = new ArrayList<>();
        for (AttackResultEntity x : resultRepository.findByReportIdOrderByTimestampDesc(r.getId())) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", x.getId());
            item.put("type", nvl(x.getType()));
            item.put("target", nvl(x.getTarget()));
            item.put("payload", nvl(x.getPayload()));
            item.put("success", Boolean.TRUE.equals(x.getSuccess()));
            item.put("blocked", Boolean.TRUE.equals(x.getBlocked()));
            item.put("responseTime", nz(x.getResponseTime()));
            item.put("timestamp", format(x.getTimestamp()));
            results.add(item);
        }

        Map<String, Object> base = new HashMap<>(toView(r));
        base.put("results", results);
        return base;
    }

    private String format(LocalDateTime value) {
        if (value == null) return "";
        Instant instant = value.atZone(ZoneId.systemDefault()).toInstant();
        return instant.toString();
    }

    private Integer nz(Integer n) {
        return n == null ? 0 : n;
    }

    private String nvl(String v) {
        return v == null ? "" : v;
    }
}
