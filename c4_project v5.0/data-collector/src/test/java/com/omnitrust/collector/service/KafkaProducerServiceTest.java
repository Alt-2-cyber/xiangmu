package com.omnitrust.collector.service;

import com.omnitrust.collector.config.CollectorProperties;
import com.omnitrust.collector.model.SecurityEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.reactive.ReactiveKafkaProducerTemplate;
import reactor.core.publisher.Mono;
import reactor.kafka.sender.SenderResult;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.HashMap;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * KafkaProducerService单元测试
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class KafkaProducerServiceTest {

    @Mock
    private ReactiveKafkaProducerTemplate<String, String> kafkaTemplate;

    private CollectorProperties properties;
    private KafkaProducerService kafkaProducerService;

    @BeforeEach
    void setUp() {
        properties = new CollectorProperties();
        properties.getKafka().setRawEventsTopic("raw-events");
        properties.getKafka().setSendTimeoutMs(5000);
        
        kafkaProducerService = new KafkaProducerService(kafkaTemplate, properties);
    }

    @Test
    @DisplayName("测试成功发送事件")
    void testSendEventSuccess() {
        // 准备测试数据
        SecurityEvent event = createTestEvent();
    
        // Mock Kafka 发送成功
        org.apache.kafka.clients.producer.RecordMetadata recordMetadata = 
            new org.apache.kafka.clients.producer.RecordMetadata(
                new org.apache.kafka.common.TopicPartition("raw-events", 0),
                0, 0, 0, 0L, 0, 0
            );
            
        SenderResult<Void> senderResult = new SenderResult<Void>() {
            @Override
            public org.apache.kafka.clients.producer.RecordMetadata recordMetadata() {
                return recordMetadata;
            }
    
            @Override
            public Exception exception() {
                return null;
            }
    
            @Override
            public Void correlationMetadata() {
                return null;
            }
        };
    
        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenReturn(Mono.just(senderResult));

        // 执行发送
        Mono<Boolean> result = kafkaProducerService.sendEvent(event);

        // 验证结果
        StepVerifier.create(result)
                .expectNext(true)
                .verifyComplete();

        verify(kafkaTemplate, times(1)).send(eq("raw-events"), eq(event.getEventId()), anyString());
    }

    @Test
    @DisplayName("测试发送事件失败")
    void testSendEventFailure() {
        // 准备测试数据
        SecurityEvent event = createTestEvent();

        // Mock Kafka发送失败
        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenReturn(Mono.error(new RuntimeException("Kafka connection failed")));

        // 执行发送
        Mono<Boolean> result = kafkaProducerService.sendEvent(event);

        // 验证结果 - 应该返回false而不是抛出异常
        StepVerifier.create(result)
                .expectNext(false)
                .verifyComplete();
    }

    @Test
    @DisplayName("测试批量发送事件")
    void testSendEventsBatch() {
        // 准备测试数据
        SecurityEvent event1 = createTestEvent();
        SecurityEvent event2 = createTestEvent();
    
        // Mock Kafka 发送成功
        org.apache.kafka.clients.producer.RecordMetadata recordMetadata = 
            new org.apache.kafka.clients.producer.RecordMetadata(
                new org.apache.kafka.common.TopicPartition("raw-events", 0),
                0, 0, 0, 0L, 0, 0
            );
    
        SenderResult<Void> senderResult = new SenderResult<Void>() {
            @Override
            public org.apache.kafka.clients.producer.RecordMetadata recordMetadata() {
                return recordMetadata;
            }
    
            @Override
            public Exception exception() {
                return null;
            }
    
            @Override
            public Void correlationMetadata() {
                return null;
            }
        };
    
        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenReturn(Mono.just(senderResult));

        // 执行批量发送
        reactor.core.publisher.Flux<Boolean> result = 
            kafkaProducerService.sendEvents(reactor.core.publisher.Flux.just(event1, event2));

        // 验证结果
        StepVerifier.create(result)
                .expectNext(true)
                .expectNext(true)
                .verifyComplete();
    }

    private SecurityEvent createTestEvent() {
        return SecurityEvent.builder()
                .eventId(java.util.UUID.randomUUID().toString())
                .eventType(SecurityEvent.EventType.HTTP_REQUEST)
                .timestamp(Instant.now())
                .sourceType("SOURCE_TYPE_SIDECAR")
                .sourceId("sidecar-001")
                .method("GET")
                .uri("/api/test")
                .sourceIp("192.168.1.100")
                .headers(new HashMap<>())
                .build();
    }
}
