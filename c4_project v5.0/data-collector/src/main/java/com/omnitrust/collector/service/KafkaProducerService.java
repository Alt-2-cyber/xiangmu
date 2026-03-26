package com.omnitrust.collector.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.omnitrust.collector.config.CollectorProperties;
import com.omnitrust.collector.model.SecurityEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.reactive.ReactiveKafkaProducerTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import javax.annotation.PostConstruct;
import java.time.Duration;

/**
 * Kafka生产者服务
 * 
 * 负责将安全事件写入Kafka
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@Slf4j
@Service
public class KafkaProducerService {

    private final ReactiveKafkaProducerTemplate<String, String> kafkaTemplate;
    private final CollectorProperties properties;
    private final ObjectMapper objectMapper;

    public KafkaProducerService(ReactiveKafkaProducerTemplate<String, String> kafkaTemplate,
                                CollectorProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    /**
     * 发送单个事件到 Kafka
     *
     * @param event 安全事件
     * @return 发送结果
     */
    public Mono<Boolean> sendEvent(SecurityEvent event) {
        return Mono.fromCallable(() -> serializeEvent(event))
                .flatMap(json -> kafkaTemplate.send(
                        properties.getKafka().getRawEventsTopic(),
                        event.getEventId(),
                        json
                ))
                .timeout(java.time.Duration.ofMillis(properties.getKafka().getSendTimeoutMs()))
                .doOnSuccess(senderResult -> {
                    if (senderResult != null) {
                        log.debug("Event sent successfully: eventId={}, partition={}, offset={}",
                                event.getEventId(),
                                senderResult.recordMetadata().partition(),
                                senderResult.recordMetadata().offset());
                    }
                })
                .doOnError(error -> log.error("Failed to send event: eventId={}, error={}",
                        event.getEventId(), error.getMessage()))
                .map(senderResult -> true)
                .onErrorReturn(false);
    }

    /**
     * 批量发送事件到Kafka
     *
     * @param events 安全事件流
     * @return 发送结果流
     */
    public Flux<Boolean> sendEvents(Flux<SecurityEvent> events) {
        return events
                .bufferTimeout(
                        properties.getKafka().getBatchSize(),
                        Duration.ofMillis(properties.getKafka().getBatchIntervalMs())
                )
                .flatMap(batch -> Flux.fromIterable(batch)
                        .flatMap(this::sendEvent)
                );
    }

    /**
     * 序列化事件为JSON
     */
    private String serializeEvent(SecurityEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize event: eventId={}, error={}",
                    event.getEventId(), e.getMessage());
            throw new RuntimeException("Failed to serialize event", e);
        }
    }
}
