package com.omnitrust.alert.consumer;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.omnitrust.alert.service.AlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class InferenceResultConsumer {

    private final AlertService alertService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "${alert.kafka.topic:inference-results}", groupId = "${spring.kafka.consumer.group-id:alert-service}")
    public void consume(String message) {
        try {
            Map<String, Object> result = objectMapper.readValue(message, new TypeReference<>() {});
            alertService.processInferenceResult(result);
        } catch (Exception e) {
            log.error("Failed to consume inference result: {}", message, e);
        }
    }
}
