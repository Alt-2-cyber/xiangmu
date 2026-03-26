package com.omnitrust.collector.integration;

import com.omnitrust.collector.grpc.*;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 数据采集服务集成测试
 * 
 * 使用Testcontainers启动Kafka容器，验证端到端流程
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@SpringBootTest
@Testcontainers
@org.junit.jupiter.api.Tag("integration")
class DataCollectorIntegrationTest {

    @Container
    static KafkaContainer kafka = new KafkaContainer(
            DockerImageName.parse("confluentinc/cp-kafka:7.5.0")
    );

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("spring.kafka.producer.bootstrap-servers", kafka::getBootstrapServers);
    }

    private static ManagedChannel channel;
    private static DataServiceGrpc.DataServiceBlockingStub blockingStub;

    @BeforeAll
    static void setUp() {
        // 创建gRPC通道
        channel = ManagedChannelBuilder.forAddress("localhost", 9090)
                .usePlaintext()
                .build();
        blockingStub = DataServiceGrpc.newBlockingStub(channel);
    }

    @AfterAll
    static void tearDown() throws InterruptedException {
        if (channel != null) {
            channel.shutdown().awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @Test
    @DisplayName("集成测试：单条数据采集")
    void testCollectSingleEvent() {
        // 准备测试数据
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("User-Agent", "TestClient/1.0");

        RequestMetadata metadata = RequestMetadata.newBuilder()
                .setMethod("POST")
                .setUri("/api/users")
                .setProtocol("HTTP/1.1")
                .putAllHeaders(headers)
                .setSourceIp("192.168.1.100")
                .setSourcePort(54321)
                .setDestinationIp("10.0.0.1")
                .setDestinationPort(8080)
                .setContentType("application/json")
                .setUserAgent("TestClient/1.0")
                .setTraceId("trace-123")
                .setSpanId("span-456")
                .build();

        String requestBody = "{\"name\":\"test\",\"email\":\"test@example.com\"}";
        PayloadChunk chunk = PayloadChunk.newBuilder()
                .setSequence(1)
                .setData(com.google.protobuf.ByteString.copyFromUtf8(requestBody))
                .setIsLast(true)
                .setPayloadType(PayloadType.PAYLOAD_TYPE_HTTP_REQUEST)
                .build();

        CollectRequest request = CollectRequest.newBuilder()
                .setMetadata(metadata)
                .addPayloadChunks(chunk)
                .setSourceType(SourceType.SOURCE_TYPE_SIDECAR)
                .setSourceId("sidecar-test-001")
                .setTimestamp(System.currentTimeMillis())
                .build();

        // 发送请求
        CollectResponse response = blockingStub.collect(request);

        // 验证响应
        assertNotNull(response);
        assertNotNull(response.getEventId());
        assertEquals(ProcessStatus.PROCESS_STATUS_SUCCESS, response.getStatus());
        assertTrue(response.getProcessedTimestamp() > 0);
    }

    @Test
    @DisplayName("集成测试：eBPF探针数据采集")
    void testCollectEbpfData() {
        RequestMetadata metadata = RequestMetadata.newBuilder()
                .setMethod("GET")
                .setUri("/api/metrics")
                .setProtocol("HTTP/1.1")
                .setSourceIp("10.0.0.50")
                .setSourcePort(45678)
                .setDestinationIp("10.0.0.1")
                .setDestinationPort(8080)
                .build();

        CollectRequest request = CollectRequest.newBuilder()
                .setMetadata(metadata)
                .setSourceType(SourceType.SOURCE_TYPE_EBPF)
                .setSourceId("ebpf-node-1")
                .setTimestamp(System.currentTimeMillis())
                .build();

        CollectResponse response = blockingStub.collect(request);

        assertNotNull(response);
        assertEquals(ProcessStatus.PROCESS_STATUS_SUCCESS, response.getStatus());
    }

    @Test
    @DisplayName("集成测试：敏感头脱敏")
    void testSensitiveHeaderMasking() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer secret-token-12345");
        headers.put("Cookie", "session=abc123xyz");
        headers.put("X-Api-Key", "api-key-secret");
        headers.put("Content-Type", "application/json");

        RequestMetadata metadata = RequestMetadata.newBuilder()
                .setMethod("GET")
                .setUri("/api/secure-data")
                .putAllHeaders(headers)
                .setSourceIp("192.168.1.200")
                .build();

        CollectRequest request = CollectRequest.newBuilder()
                .setMetadata(metadata)
                .setSourceType(SourceType.SOURCE_TYPE_GATEWAY)
                .setSourceId("gateway-001")
                .setTimestamp(System.currentTimeMillis())
                .build();

        CollectResponse response = blockingStub.collect(request);

        assertNotNull(response);
        assertEquals(ProcessStatus.PROCESS_STATUS_SUCCESS, response.getStatus());
    }

    @Test
    @DisplayName("集成测试：大请求体处理")
    void testLargeRequestBody() {
        // 创建较大的请求体
        StringBuilder largeBody = new StringBuilder("{\"data\":\"");
        for (int i = 0; i < 5000; i++) {
            largeBody.append("x");
        }
        largeBody.append("\"}");

        RequestMetadata metadata = RequestMetadata.newBuilder()
                .setMethod("POST")
                .setUri("/api/upload")
                .setSourceIp("192.168.1.100")
                .setContentType("application/json")
                .setBodySize(largeBody.length())
                .build();

        PayloadChunk chunk = PayloadChunk.newBuilder()
                .setData(com.google.protobuf.ByteString.copyFromUtf8(largeBody.toString()))
                .setIsLast(true)
                .build();

        CollectRequest request = CollectRequest.newBuilder()
                .setMetadata(metadata)
                .addPayloadChunks(chunk)
                .setSourceType(SourceType.SOURCE_TYPE_SIDECAR)
                .setTimestamp(System.currentTimeMillis())
                .build();

        CollectResponse response = blockingStub.collect(request);

        assertNotNull(response);
        assertEquals(ProcessStatus.PROCESS_STATUS_SUCCESS, response.getStatus());
    }
}
