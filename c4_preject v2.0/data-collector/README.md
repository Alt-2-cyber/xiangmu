# Data Collector Service

数据采集服务 - 负责接收来自 eBPF 探针、Sidecar 代理的请求数据，进行标准化处理后写入 Kafka。

## 功能特性

- ✅ gRPC 服务支持单条、批量、双向流式数据采集
- ✅ 数据标准化和敏感信息脱敏
- ✅ Kafka 响应式生产者，支持批量写入
- ✅ 健康检查和监控端点
- ✅ 高性能设计，支持 10,000+ QPS
- ✅ 完整的单元测试和集成测试

## 技术栈

- Spring Boot 3.2.3
- Spring WebFlux (响应式编程)
- gRPC (grpc-spring-boot-starter)
- Apache Kafka (spring-kafka reactive)
- Protobuf
- Lombok
- JUnit 5 + Mockito + Testcontainers

## 快速开始

### 前置条件

- Java 17+
- Maven 3.8+
- Docker (用于运行 Kafka)
- Docker Compose (可选)

### 本地运行

1. **启动 Kafka**

```bash
# 使用 Docker 启动 Kafka
docker run -d --name kafka \
  -p 9092:9092 \
  -e KAFKA_NODE_ID=1 \
  -e KAFKA_LISTENER_SECURITY_PROTOCOL_MAP=CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT \
  -e KAFKA_ADVERTISED_LISTENERS=PLAINTEXT://localhost:9092 \
  -e KAFKA_PROCESS_ROLES=broker,controller \
  -e KAFKA_CONTROLLER_QUORUM_VOTERS=1@localhost:29093 \
  -e KAFKA_LISTENERS=PLAINTEXT://0.0.0.0:9092,CONTROLLER://0.0.0.0:29093 \
  -e KAFKA_INTER_BROKER_LISTENER_NAME=PLAINTEXT \
  -e KAFKA_CONTROLLER_LISTENER_NAMES=CONTROLLER \
  -e KAFKA_CLUSTER_ID=MkU3OEVBNTcwNTJENDM2Qk \
  confluentinc/cp-kafka:7.5.0
```

2. **构建项目**

```bash
mvn clean package
```

3. **运行服务**

```bash
java -jar target/data-collector-1.0.0-SNAPSHOT.jar
```

或者使用 Maven:

```bash
mvn spring-boot:run
```

### Docker 运行

```bash
# 构建镜像
docker build -t data-collector:latest .

# 运行容器
docker run -d --name data-collector \
  -p 8080:8080 \
  -p 9090:9090 \
  -e KAFKA_BOOTSTRAP_SERVERS=kafka:9092 \
  data-collector:latest
```

## 配置说明

### 环境变量

| 变量名 | 默认值 | 说明 |
|--------|--------|------|
| KAFKA_BOOTSTRAP_SERVERS | localhost:9092 | Kafka 集群地址 |
| KAFKA_RAW_EVENTS_TOPIC | raw-events | 原始事件主题 |
| GRPC_PORT | 9090 | gRPC 服务端口 |

### application.yml 配置

```yaml
# 数据采集器配置
collector:
  kafka:
    raw-events-topic: raw-events
    batch-size: 100
    batch-interval-ms: 100
    send-timeout-ms: 5000
  
  sensitive:
    enabled: true
    sensitive-headers:
      - authorization
      - cookie
      - x-api-key
    sensitive-params:
      - password
      - token
    mask-char: "******"
    max-body-length: 4096
  
  performance:
    max-concurrency: 10000
    queue-capacity: 50000
    processing-timeout-ms: 1000
```

## API 文档

### gRPC 服务

服务定义在 `data_service.proto` 文件中。

#### 1. 单条数据采集 (Collect)

```protobuf
rpc Collect(CollectRequest) returns (CollectResponse);
```

**请求示例:**

```json
{
  "metadata": {
    "method": "GET",
    "uri": "/api/users?id=1",
    "protocol": "HTTP/1.1",
    "headers": {
      "Content-Type": "application/json"
    },
    "source_ip": "192.168.1.100",
    "source_port": 54321,
    "destination_ip": "10.0.0.1",
    "destination_port": 8080
  },
  "source_type": "SOURCE_TYPE_SIDECAR",
  "source_id": "sidecar-001",
  "timestamp": 1234567890000
}
```

**响应示例:**

```json
{
  "event_id": "550e8400-e29b-41d4-a716-446655440000",
  "status": "PROCESS_STATUS_SUCCESS",
  "processed_timestamp": 1234567890123
}
```

#### 2. 批量数据采集 (CollectStream)

```protobuf
rpc CollectStream(stream CollectRequest) returns (CollectResponse);
```

#### 3. 双向流式数据采集 (CollectBidirectionalStream)

```protobuf
rpc CollectBidirectionalStream(stream CollectRequest) returns (stream CollectResponse);
```

### REST API

#### 健康检查

```bash
GET /actuator/health
```

响应:

```json
{
  "status": "UP",
  "components": {
    "diskSpace": {
      "status": "UP"
    },
    "ping": {
      "status": "UP"
    }
  }
}
```

#### 指标监控

```bash
GET /actuator/metrics
GET /actuator/prometheus
```

## 测试

### 单元测试

```bash
# 运行所有单元测试（排除集成测试）
mvn test

# 运行特定测试类
mvn test -Dtest=DataNormalizerTest
mvn test -Dtest=KafkaProducerServiceTest
mvn test -Dtest=DataServiceGrpcImplTest
```

### 集成测试

集成测试需要 Docker 环境。

```bash
# 启动 Docker Desktop
# 然后运行集成测试
mvn test -DexcludedGroups=
```

### 性能测试

```bash
# 运行性能测试
mvn test -Dgroups=performance
```

性能测试结果示例:

```
========================================
数据标准化性能测试结果:
处理数量: 10000
处理时间: 856 ms
实际QPS: 11682.24
目标QPS: 10000
========================================
```

## 监控和运维

### 日志

日志文件位置: `logs/data-collector.log`

日志级别配置:

```yaml
logging:
  level:
    com.omnitrust: DEBUG
    io.grpc: INFO
    org.springframework.kafka: INFO
```

### 指标

关键指标:

- `collector.events.total` - 处理的总事件数
- `collector.events.success` - 成功处理的事件数
- `collector.events.failure` - 失败的事件数
- `collector.processing.latency` - 处理延迟分布
- `collector.kafka.send.latency` - Kafka 发送延迟

### 健康检查

Docker 容器健康检查配置:

```dockerfile
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
    CMD curl -f http://localhost:8080/actuator/health || exit 1
```

## 性能优化

### 已实现的优化

1. **响应式编程** - 使用 Spring WebFlux 和 Reactor 实现非阻塞 I/O
2. **批量处理** - Kafka 批量发送，减少网络开销
3. **异步处理** - gRPC 异步响应，提高吞吐量
4. **连接池** - Kafka 生产者连接池复用
5. **压缩** - Kafka 消息使用 LZ4 压缩

### 性能基准

- ✅ 单实例支持 10,000+ QPS
- ✅ 处理延迟 P99 < 50ms
- ✅ Kafka 写入延迟 P99 < 50ms

## 故障排查

### 常见问题

1. **Kafka 连接失败**

```
错误: Failed to send event: Kafka connection failed
解决: 检查 KAFKA_BOOTSTRAP_SERVERS 配置，确保 Kafka 服务运行正常
```

2. **gRPC 端口被占用**

```
错误: Port 9090 already in use
解决: 修改 GRPC_PORT 环境变量或停止占用端口的进程
```

3. **内存不足**

```
错误: Java heap space
解决: 调整 JVM 参数: -Xms512m -Xmx1024m
```

## 开发指南

### 项目结构

```
data-collector/
├── src/main/
│   ├── java/com/omnitrust/collector/
│   │   ├── config/          # 配置类
│   │   ├── model/           # 数据模型
│   │   ├── service/         # 业务服务
│   │   │   ├── grpc/        # gRPC 服务实现
│   │   │   ├── DataNormalizer.java
│   │   │   └── KafkaProducerService.java
│   │   └── DataCollectorApplication.java
│   ├── proto/               # Protobuf 定义
│   └── resources/
│       └── application.yml  # 配置文件
├── src/test/
│   ├── java/                # 测试代码
│   └── resources/           # 测试资源
├── Dockerfile               # Docker 构建文件
└── pom.xml                  # Maven 配置
```

### 添加新的数据源类型

1. 在 `data_service.proto` 中添加新的 `SourceType` 枚举值
2. 重新生成 Protobuf 代码: `mvn compile`
3. 更新 `DataNormalizer` 处理新类型

### 扩展脱敏规则

在 `application.yml` 中添加新的敏感字段:

```yaml
collector:
  sensitive:
    sensitive-headers:
      - authorization
      - cookie
      - x-custom-secret  # 新增
    sensitive-params:
      - password
      - token
      - custom-key       # 新增
```

## 许可证

Copyright © 2024 OmniTrust Team
