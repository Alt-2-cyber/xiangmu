package com.omnitrust.collector.service.grpc;

import com.omnitrust.collector.grpc.*;
import com.omnitrust.collector.model.SecurityEvent;
import com.omnitrust.collector.service.DataNormalizer;
import com.omnitrust.collector.service.KafkaProducerService;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * gRPC服务单元测试
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class DataServiceGrpcImplTest {

    @Mock
    private DataNormalizer dataNormalizer;

    @Mock
    private KafkaProducerService kafkaProducerService;

    private DataServiceGrpcImpl dataService;

    @BeforeEach
    void setUp() {
        dataService = new DataServiceGrpcImpl(dataNormalizer, kafkaProducerService);
    }

    @Test
    @DisplayName("测试单条数据采集成功")
    void testCollectSuccess() throws InterruptedException {
        // 准备测试数据
        CollectRequest request = createTestRequest();
        SecurityEvent event = createTestEvent();

        // Mock 数据标准化
        when(dataNormalizer.normalize(any(CollectRequest.class))).thenReturn(event);

        // Mock Kafka发送成功
        when(kafkaProducerService.sendEvent(any(SecurityEvent.class)))
                .thenReturn(Mono.just(true));

        // 创建响应观察者
        CountDownLatch latch = new CountDownLatch(1);
        TestStreamObserver responseObserver = new TestStreamObserver(latch);

        // 执行测试
        dataService.collect(request, responseObserver);

        // 等待异步完成
        assertTrue(latch.await(5, TimeUnit.SECONDS));

        // 验证结果
        assertNotNull(responseObserver.getResponse());
        assertEquals(event.getEventId(), responseObserver.getResponse().getEventId());
        assertEquals(ProcessStatus.PROCESS_STATUS_SUCCESS, responseObserver.getResponse().getStatus());

        // 验证调用
        verify(dataNormalizer, times(1)).normalize(any(CollectRequest.class));
        verify(kafkaProducerService, times(1)).sendEvent(any(SecurityEvent.class));
    }

    @Test
    @DisplayName("测试单条数据采集失败")
    void testCollectFailure() throws InterruptedException {
        // 准备测试数据
        CollectRequest request = createTestRequest();
        SecurityEvent event = createTestEvent();

        // Mock 数据标准化
        when(dataNormalizer.normalize(any(CollectRequest.class))).thenReturn(event);

        // Mock Kafka发送失败
        when(kafkaProducerService.sendEvent(any(SecurityEvent.class)))
                .thenReturn(Mono.just(false));

        // 创建响应观察者
        CountDownLatch latch = new CountDownLatch(1);
        TestStreamObserver responseObserver = new TestStreamObserver(latch);

        // 执行测试
        dataService.collect(request, responseObserver);

        // 等待异步完成
        assertTrue(latch.await(5, TimeUnit.SECONDS));

        // 验证结果
        assertNotNull(responseObserver.getResponse());
        assertEquals(ProcessStatus.PROCESS_STATUS_FAILED, responseObserver.getResponse().getStatus());
    }

    @Test
    @DisplayName("测试数据标准化异常")
    void testNormalizeException() throws InterruptedException {
        // 准备测试数据
        CollectRequest request = createTestRequest();

        // Mock 数据标准化抛出异常
        when(dataNormalizer.normalize(any(CollectRequest.class)))
                .thenThrow(new RuntimeException("Normalization failed"));

        // 创建响应观察者
        CountDownLatch latch = new CountDownLatch(1);
        TestStreamObserver responseObserver = new TestStreamObserver(latch);

        // 执行测试
        dataService.collect(request, responseObserver);

        // 等待异步完成
        assertTrue(latch.await(5, TimeUnit.SECONDS));

        // 验证结果
        assertNotNull(responseObserver.getResponse());
        assertEquals(ProcessStatus.PROCESS_STATUS_FAILED, responseObserver.getResponse().getStatus());
        assertTrue(responseObserver.getResponse().getErrorMessage().contains("Normalization failed"));
    }

    @Test
    @DisplayName("测试Kafka发送异常")
    void testKafkaSendException() throws InterruptedException {
        // 准备测试数据
        CollectRequest request = createTestRequest();
        SecurityEvent event = createTestEvent();

        // Mock 数据标准化
        when(dataNormalizer.normalize(any(CollectRequest.class))).thenReturn(event);

        // Mock Kafka发送抛出异常
        when(kafkaProducerService.sendEvent(any(SecurityEvent.class)))
                .thenReturn(Mono.error(new RuntimeException("Kafka connection failed")));

        // 创建响应观察者
        CountDownLatch latch = new CountDownLatch(1);
        TestStreamObserver responseObserver = new TestStreamObserver(latch);

        // 执行测试
        dataService.collect(request, responseObserver);

        // 等待异步完成
        assertTrue(latch.await(5, TimeUnit.SECONDS));

        // 验证结果
        assertNotNull(responseObserver.getResponse());
        assertEquals(ProcessStatus.PROCESS_STATUS_FAILED, responseObserver.getResponse().getStatus());
        assertTrue(responseObserver.getResponse().getErrorMessage().contains("Kafka connection failed"));
    }

    /**
     * 创建测试请求
     */
    private CollectRequest createTestRequest() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");

        RequestMetadata metadata = RequestMetadata.newBuilder()
                .setMethod("GET")
                .setUri("/api/test")
                .setProtocol("HTTP/1.1")
                .putAllHeaders(headers)
                .setSourceIp("192.168.1.100")
                .setSourcePort(54321)
                .setDestinationIp("10.0.0.1")
                .setDestinationPort(8080)
                .build();

        return CollectRequest.newBuilder()
                .setMetadata(metadata)
                .setSourceType(SourceType.SOURCE_TYPE_SIDECAR)
                .setSourceId("sidecar-001")
                .setTimestamp(System.currentTimeMillis())
                .build();
    }

    /**
     * 创建测试事件
     */
    private SecurityEvent createTestEvent() {
        return SecurityEvent.builder()
                .eventId(java.util.UUID.randomUUID().toString())
                .eventType(SecurityEvent.EventType.HTTP_REQUEST)
                .timestamp(java.time.Instant.now())
                .sourceType("SOURCE_TYPE_SIDECAR")
                .sourceId("sidecar-001")
                .method("GET")
                .uri("/api/test")
                .sourceIp("192.168.1.100")
                .build();
    }

    /**
     * 测试用StreamObserver
     */
    private static class TestStreamObserver implements StreamObserver<CollectResponse> {
        private final CountDownLatch latch;
        private CollectResponse response;
        private Throwable error;

        public TestStreamObserver(CountDownLatch latch) {
            this.latch = latch;
        }

        @Override
        public void onNext(CollectResponse response) {
            this.response = response;
        }

        @Override
        public void onError(Throwable t) {
            this.error = t;
            latch.countDown();
        }

        @Override
        public void onCompleted() {
            latch.countDown();
        }

        public CollectResponse getResponse() {
            return response;
        }

        public Throwable getError() {
            return error;
        }
    }
}
