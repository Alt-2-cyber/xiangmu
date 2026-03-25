# Policy Manager Service

策略管理服务，负责维护安全策略并与 OPA 集成进行决策。

## 功能特性

### 1. 策略管理 REST API

| 端点 | 方法 | 功能 |
|------|------|------|
| `/api/v1/policies` | GET | 查询所有策略 |
| `/api/v1/policies/{id}` | GET | 查询单个策略 |
| `/api/v1/policies` | POST | 创建策略 |
| `/api/v1/policies/{id}` | PUT | 更新策略 |
| `/api/v1/policies/{id}` | DELETE | 删除策略 |
| `/api/v1/policies/{id}/enable` | POST | 启用策略 |
| `/api/v1/policies/{id}/disable` | POST | 禁用策略 |
| `/api/v1/policies/{id}/rollback/{version}` | POST | 回滚策略 |
| `/api/v1/policies/{id}/versions` | GET | 查询版本历史 |

### 2. 决策评估 API

| 端点 | 方法 | 功能 |
|------|------|------|
| `/api/v1/decisions` | POST | 评估安全事件 |
| `/api/v1/decisions/batch` | POST | 批量评估 |
| `/api/v1/decisions/check` | POST | 检查是否允许 |

### 3. 策略类型

- **BLACKLIST** - 黑名单策略
- **WHITELIST** - 白名单策略
- **RATE_LIMIT** - 限流规则
- **BLOCK** - 阻断规则
- **WAF** - WAF 规则
- **CUSTOM** - 自定义规则

### 4. 决策动作

- **ALLOW** - 允许
- **BLOCK** - 阻断
- **SANDBOX** - 沙箱模式（观察）

## 技术栈

| 组件 | 技术 | 版本 |
|------|------|------|
| 框架 | Spring Boot | 3.2.3 |
| 数据库 | PostgreSQL | 15.x |
| 缓存 | Redis | 7.x |
| 决策引擎 | OPA | 0.60.x |
| ORM | Spring Data JPA | 3.2.x |

## 快速开始

### 1. 启动依赖服务

```bash
docker-compose up -d postgres redis opa
```

### 2. 构建并运行

```bash
# 构建
mvn clean package

# 运行
java -jar target/policy-manager-1.0.0.jar

# 或使用 Maven
mvn spring-boot:run
```

### 3. 使用 Docker Compose

```bash
docker-compose up -d
```

## API 使用示例

### 创建黑名单策略

```bash
curl -X POST http://localhost:8082/api/v1/policies \
  -H "Content-Type: application/json" \
  -H "X-User-Id: admin" \
  -d '{
    "name": "blacklist-policy",
    "description": "IP 黑名单",
    "type": "BLACKLIST",
    "content": "{\"ips\": [\"192.168.1.100\", \"10.0.0.50\"]}",
    "priority": 100
  }'
```

### 创建 WAF 策略

```bash
curl -X POST http://localhost:8082/api/v1/policies \
  -H "Content-Type: application/json" \
  -H "X-User-Id: admin" \
  -d '{
    "name": "waf-policy",
    "description": "WAF 攻击检测",
    "type": "WAF",
    "content": "{\"confidence_threshold\": 0.8}",
    "priority": 90
  }'
```

### 查询所有策略

```bash
curl http://localhost:8082/api/v1/policies
```

### 评估安全事件

```bash
curl -X POST http://localhost:8082/api/v1/decisions \
  -H "Content-Type: application/json" \
  -d '{
    "eventId": "event-001",
    "eventType": "http_request",
    "sourceIp": "192.168.1.100",
    "method": "GET",
    "uri": "/api/users",
    "attackType": "sql_injection",
    "confidence": 0.95
  }'
```

### 回滚策略

```bash
curl -X POST http://localhost:8082/api/v1/policies/{id}/rollback/1 \
  -H "X-User-Id: admin"
```

## OPA 策略示例

### 黑名单策略 (Rego)

```rego
package security

blacklist_ips = {
    "192.168.1.100",
    "10.0.0.50"
}

deny[msg] {
    input.source_ip in blacklist_ips
    msg := sprintf("IP %s is in blacklist", [input.source_ip])
}
```

### WAF 策略 (Rego)

```rego
package security

waf_threshold = 0.8

deny[msg] {
    input.attack_type != "normal"
    input.confidence >= waf_threshold
    msg := sprintf("WAF: %s attack detected", [input.attack_type])
}
```

## 性能指标

| 指标 | 目标 | 说明 |
|------|------|------|
| 策略下发延迟 | ≤ 3s | API 到 OPA 生效 |
| 决策调用 P99 | ≤ 5ms | OPA 评估延迟 |
| 策略查询 QPS | > 1000 | Redis 缓存 |

## 监控

### 健康检查

```bash
curl http://localhost:8082/actuator/health
```

### Prometheus 指标

```bash
curl http://localhost:8082/actuator/prometheus
```

## 配置说明

### 环境变量

| 变量 | 默认值 | 说明 |
|------|--------|------|
| DB_HOST | localhost | 数据库主机 |
| DB_PORT | 5432 | 数据库端口 |
| DB_NAME | policy_db | 数据库名称 |
| DB_USERNAME | postgres | 数据库用户名 |
| DB_PASSWORD | postgres | 数据库密码 |
| REDIS_HOST | localhost | Redis 主机 |
| REDIS_PORT | 6379 | Redis 端口 |
| OPA_URL | http://localhost:8181 | OPA 服务地址 |
| BLOCKCHAIN_ENABLED | false | 是否启用区块链 |

## 测试

### 运行单元测试

```bash
mvn test
```

### 运行集成测试

```bash
mvn verify
```

## Swagger UI

访问 API 文档：http://localhost:8082/swagger-ui.html

## 许可证

Copyright (c) 2024 OmniTrust Team
