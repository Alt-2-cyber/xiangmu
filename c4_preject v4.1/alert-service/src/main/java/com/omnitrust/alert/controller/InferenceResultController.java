package com.omnitrust.alert.controller;

import com.omnitrust.alert.common.ApiResponse;
import com.omnitrust.alert.service.AlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/inference-results")
@RequiredArgsConstructor
@Slf4j
public class InferenceResultController {

    private final AlertService alertService;

    @PostMapping
    public ResponseEntity<ApiResponse<Void>> ingest(@RequestBody Map<String, Object> result) {
        log.info("ingest inference result eventId={}", result.get("eventId"));
        alertService.processInferenceResult(result);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
