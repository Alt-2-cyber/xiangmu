# API Gateway

API 网关，作为所有外部请求的统一入口，提供认证鉴权、限流、路由转发、日志记录等功能。

## 功能特性

### 1. 路由转发

| 路径 | 目标服务 | 说明 |
|------|---------|------|
| `/api/v1/collect/**` | data-collector | 数据采集服务 |
| `/api/v1/inference/**` | ai-inference | AI 推理服务 |
| `/api/v1/policies/**` | policy-manager | 策略管理服务 |
| `/api/v1/decisions/**` | policy-manager | 决策服务 |
| `/api/v1/evidence/**` | blockchain-service | 区块链服务 |
| `/api/v1/alerts/**` | alert-service | 告警服务 |
| `/ws/alerts/**` | alert-service | WebSocket 告警 |

### 2. 认证鉴权

- JWT Token 验证
- 白名单路径（不需要认证）
- 用户信息传递（X-User-Id, X-User-Role）

### 3. 限流

- 基于 IP 或用户的限流
- 令牌桶算法
- 可配置阈值

### 4. 日志记录

- TraceId 生成和传递
- 请求/响应日志
- 响应时间统计

### 5. 统一错误处理

- 标准错误格式
- 错误日志记录

## 技术栈

| 组件 | 技术 | 版本 |
|------|------|------|
| 框架 | Spring Cloud Gateway | 4.x |
| 认证 | JWT | 0.12.3 |
| 限流 | Redis | - |

## 快速开始

### 1. 构建并运行

```bash
# 构建
mvn clean package

# 运行
java -jar target/api-gateway-1.0.0.jar
```

### 2. 使用 Docker

```bash
docker build -t api-gateway .
docker run -p 8080:8080 api-gateway
```

## 配置说明

### JWT 配置

```yaml
jwt:
  enabled: true
  secret: your-secret-key
```

### 限流配置

```yaml
rate-limit:
  enabled: true
  requests-per-second: 100
  burst-capacity: 200
```

### 路由配置

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: policy-manager
          uri: lb://policy-manager
          predicates:
            - Path=/api/v1/policies/**
```

## API 使用示例

### 获取 JWT Token

```bash
# 假设有一个认证服务
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin"}'
```

### 访问受保护的 API

```bash
curl http://localhost:8080/api/v1/policies \
  -H "Authorization: Bearer <your-token>"
```

### 健康检查

```bash
curl http://localhost:8080/actuator/health
```

## 性能指标

| 指标 | 目标 | 说明 |
|------|------|------|
| 网关延迟 | ≤ 5ms | P99 |
| 并发 RPS | 10,000+ | 单实例 |
| 限流精度 | 秒级 | 基于 Redis |

## 监控

### Actuator 端点

- `/actuator/health` - 健康检查
- `/actuator/metrics` - 指标
- `/actuator/gateway` - 路由信息

### Prometheus 指标

```bash
curl http://localhost:8080/actuator/prometheus
```

## 测试

### 单元测试

```bash
mvn test
```

### 集成测试

```bash
mvn verify
```

## 许可证

Copyright (c) 2024 OmniTrust Team
