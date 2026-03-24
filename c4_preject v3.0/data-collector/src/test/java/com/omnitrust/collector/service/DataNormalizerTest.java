package com.omnitrust.collector.service;

import com.omnitrust.collector.config.CollectorProperties;
import com.omnitrust.collector.grpc.*;
import com.omnitrust.collector.model.SecurityEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DataNormalizer单元测试
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class DataNormalizerTest {

    @InjectMocks
    private DataNormalizer dataNormalizer;

    private CollectorProperties properties;

    @BeforeEach
    void setUp() {
        properties = new CollectorProperties();
        properties.getSensitive().setEnabled(true);
        properties.getSensitive().setSensitiveHeaders(List.of("authorization", "cookie"));
        properties.getSensitive().setSensitiveParams(List.of("password", "token"));
        properties.getSensitive().setMaskChar("******");
        properties.getSensitive().setMaxBodyLength(4096);
        
        dataNormalizer = new DataNormalizer(properties);
    }

    @Test
    @DisplayName("测试基本请求标准化")
    void testNormalizeBasicRequest() {
        // 准备测试数据
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("User-Agent", "Mozilla/5.0");

        RequestMetadata metadata = RequestMetadata.newBuilder()
                .setMethod("GET")
                .setUri("/api/users?id=1")
                .setProtocol("HTTP/1.1")
                .putAllHeaders(headers)
                .setSourceIp("192.168.1.100")
                .setSourcePort(54321)
                .setDestinationIp("10.0.0.1")
                .setDestinationPort(8080)
                .setUserAgent("Mozilla/5.0")
                .setContentType("application/json")
                .build();

        CollectRequest request = CollectRequest.newBuilder()
                .setMetadata(metadata)
                .setSourceType(SourceType.SOURCE_TYPE_SIDECAR)
                .setSourceId("sidecar-001")
                .setTimestamp(System.currentTimeMillis())
                .build();

        // 执行标准化
        SecurityEvent event = dataNormalizer.normalize(request);

        // 验证结果
        assertNotNull(event);
        assertNotNull(event.getEventId());
        assertEquals(SecurityEvent.EventType.HTTP_REQUEST, event.getEventType());
        assertEquals("GET", event.getMethod());
        assertEquals("/api/users?id=1", event.getUri());
        assertEquals("HTTP/1.1", event.getProtocol());
        assertEquals("192.168.1.100", event.getSourceIp());
        assertEquals(54321, event.getSourcePort());
        assertEquals("10.0.0.1", event.getDestinationIp());
        assertEquals(8080, event.getDestinationPort());
        assertEquals("SOURCE_TYPE_SIDECAR", event.getSourceType());
        assertEquals("sidecar-001", event.getSourceId());
    }

    @Test
    @DisplayName("测试敏感请求头脱敏")
    void testSensitiveHeaderMasking() {
        // 准备包含敏感头的测试数据
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer secret-token");
        headers.put("Cookie", "session=abc123");
        headers.put("Content-Type", "application/json");

        RequestMetadata metadata = RequestMetadata.newBuilder()
                .setMethod("POST")
                .setUri("/api/login")
                .putAllHeaders(headers)
                .setSourceIp("192.168.1.100")
                .build();

        CollectRequest request = CollectRequest.newBuilder()
                .setMetadata(metadata)
                .setSourceType(SourceType.SOURCE_TYPE_EBPF)
                .setTimestamp(System.currentTimeMillis())
                .build();

        // 执行标准化
        SecurityEvent event = dataNormalizer.normalize(request);

        // 验证敏感头已脱敏
        assertEquals("******", event.getHeaders().get("Authorization"));
        assertEquals("******", event.getHeaders().get("Cookie"));
        assertEquals("application/json", event.getHeaders().get("Content-Type"));
    }

    @Test
    @DisplayName("测试请求体提取")
    void testBodyExtraction() {
        // 准备包含请求体的测试数据
        String bodyContent = "{\"username\":\"admin\",\"password\":\"secret\"}";
        
        RequestMetadata metadata = RequestMetadata.newBuilder()
                .setMethod("POST")
                .setUri("/api/login")
                .setSourceIp("192.168.1.100")
                .build();

        PayloadChunk chunk = PayloadChunk.newBuilder()
                .setSequence(1)
                .setData(com.google.protobuf.ByteString.copyFromUtf8(bodyContent))
                .setIsLast(true)
                .setPayloadType(PayloadType.PAYLOAD_TYPE_HTTP_REQUEST)
                .build();

        CollectRequest request = CollectRequest.newBuilder()
                .setMetadata(metadata)
                .addPayloadChunks(chunk)
                .setSourceType(SourceType.SOURCE_TYPE_SIDECAR)
                .setTimestamp(System.currentTimeMillis())
                .build();

        // 执行标准化
        SecurityEvent event = dataNormalizer.normalize(request);

        // 验证请求体
        assertNotNull(event.getBody());
        assertTrue(event.getBody().contains("username"));
        assertNotNull(event.getPayloadHash());
        assertFalse(event.getPayloadHash().isEmpty());
    }

    @Test
    @DisplayName("测试长请求体截断")
    void testLongBodyTruncation() {
        // 准备超长请求体
        StringBuilder longBody = new StringBuilder();
        for (int i = 0; i < 5000; i++) {
            longBody.append("a");
        }

        RequestMetadata metadata = RequestMetadata.newBuilder()
                .setMethod("POST")
                .setUri("/api/data")
                .setSourceIp("192.168.1.100")
                .build();

        PayloadChunk chunk = PayloadChunk.newBuilder()
                .setData(com.google.protobuf.ByteString.copyFromUtf8(longBody.toString()))
                .setIsLast(true)
                .build();

        CollectRequest request = CollectRequest.newBuilder()
                .setMetadata(metadata)
                .addPayloadChunks(chunk)
                .setSourceType(SourceType.SOURCE_TYPE_SIDECAR)
                .setTimestamp(System.currentTimeMillis())
                .build();

        // 执行标准化
        SecurityEvent event = dataNormalizer.normalize(request);

        // 验证请求体被截断
        assertTrue(event.getBody().contains("[TRUNCATED]"));
    }

    @Test
    @DisplayName("测试不同源类型")
    void testDifferentSourceTypes() {
        RequestMetadata metadata = RequestMetadata.newBuilder()
                .setMethod("GET")
                .setUri("/api/test")
                .setSourceIp("192.168.1.100")
                .build();

        // 测试eBPF源
        CollectRequest ebpfRequest = CollectRequest.newBuilder()
                .setMetadata(metadata)
                .setSourceType(SourceType.SOURCE_TYPE_EBPF)
                .setSourceId("ebpf-001")
                .setTimestamp(System.currentTimeMillis())
                .build();

        SecurityEvent ebpfEvent = dataNormalizer.normalize(ebpfRequest);
        assertEquals("SOURCE_TYPE_EBPF", ebpfEvent.getSourceType());
        assertEquals("ebpf-001", ebpfEvent.getSourceId());

        // 测试Gateway源
        CollectRequest gatewayRequest = CollectRequest.newBuilder()
                .setMetadata(metadata)
                .setSourceType(SourceType.SOURCE_TYPE_GATEWAY)
                .setSourceId("gateway-001")
                .setTimestamp(System.currentTimeMillis())
                .build();

        SecurityEvent gatewayEvent = dataNormalizer.normalize(gatewayRequest);
        assertEquals("SOURCE_TYPE_GATEWAY", gatewayEvent.getSourceType());
        assertEquals("gateway-001", gatewayEvent.getSourceId());
    }
}
