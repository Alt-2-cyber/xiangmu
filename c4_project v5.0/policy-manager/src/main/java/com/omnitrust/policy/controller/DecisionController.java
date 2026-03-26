package com.omnitrust.policy.controller;

import com.omnitrust.policy.common.ApiResponse;
import com.omnitrust.policy.model.*;
import com.omnitrust.policy.service.DecisionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/decisions")
@Tag(name = "Decision", description = "决策评估接口")
@Slf4j
@RequiredArgsConstructor
public class DecisionController {

    private final DecisionService decisionService;

    @PostMapping
    @Operation(summary = "评估安全事件", description = "调用 OPA 评估安全事件，返回决策结果")
    public ResponseEntity<ApiResponse<DecisionResult>> evaluate(@Valid @RequestBody SecurityEvent event) {
        log.info("Evaluating event: id={}, type={}", event.getEventId(), event.getEventType());

        DecisionResult result = decisionService.decide(event);

        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @PostMapping("/batch")
    @Operation(summary = "批量评估", description = "批量评估多个安全事件")
    public ResponseEntity<ApiResponse<List<DecisionResult>>> evaluateBatch(
            @Valid @RequestBody List<SecurityEvent> events) {
        log.info("Batch evaluating {} events", events.size());

        List<DecisionResult> results = decisionService.decideBatch(events);

        return ResponseEntity.ok(ApiResponse.ok(results));
    }

    @PostMapping("/check")
    @Operation(summary = "检查是否允许", description = "检查事件是否应该被允许")
    public ResponseEntity<ApiResponse<Boolean>> checkAllowed(@Valid @RequestBody SecurityEvent event) {
        boolean allowed = decisionService.isAllowed(event);
        return ResponseEntity.ok(ApiResponse.ok(allowed));
    }
}
