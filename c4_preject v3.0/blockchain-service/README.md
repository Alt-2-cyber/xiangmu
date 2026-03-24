# Blockchain Service

区块链服务，与 Hyperledger Fabric 联盟链交互，提供证据哈希上链、策略同步、链上事件监听等功能。

## 功能特性

### 1. REST API

| 端点 | 方法 | 功能 |
|------|------|------|
| `/api/v1/evidence` | POST | 提交证据哈希 |
| `/api/v1/evidence/batch` | POST | 批量提交证据 |
| `/api/v1/evidence/{eventId}` | GET | 查询证据 |
| `/api/v1/transactions/{txId}` | GET | 查询交易 |
| `/api/v1/evidence/verify` | GET | 验证证据 |
| `/api/v1/statistics` | GET | 获取统计信息 |
| `/api/v1/audit` | POST | 提交审计日志 |

### 2. 证据类型

- **POLICY_CHANGE** - 策略变更
- **AUDIT_LOG** - 审计日志
- **SECURITY_EVENT** - 安全事件
- **ALERT_EVENT** - 告警事件
- **SYSTEM_CONFIG** - 系统配置

### 3. 智能合约功能

- `PutEvidence` - 存储证据到链上
- `GetEvidence` - 查询证据
- `VerifyEvidence` - 验证证据是否存在
- `QueryByType` - 按类型查询
- `QueryByRefID` - 按关联 ID 查询
- `GetHistory` - 获取证据历史
- `UpdateEvidence` - 更新证据
- `DeleteEvidence` - 删除证据

## 技术栈

| 组件 | 技术 | 版本 |
|------|------|------|
| 框架 | Spring Boot | 3.2.3 |
| 区块链 | Hyperledger Fabric | 2.5.4 |
| 智能合约 | Go | 1.20+ |

## 快速开始

### 1. 构建并运行

```bash
# 构建
mvn clean package

# 运行
java -jar target/blockchain-service-1.0.0.jar

# 或使用 Maven
mvn spring-boot:run
```

### 2. 使用 Docker Compose

```bash
docker-compose up -d
```

## API 使用示例

### 提交证据

```bash
curl -X POST http://localhost:8083/api/v1/evidence \
  -H "Content-Type: application/json" \
  -d '{
    "eventId": "event-001",
    "type": "AUDIT_LOG",
    "refId": "policy-001",
    "metadata": "Policy created"
  }'
```

### 查询证据

```bash
curl http://localhost:8083/api/v1/evidence/event-001
```

### 验证证据

```bash
curl "http://localhost:8083/api/v1/evidence/verify?hash=abc123"
```

### 批量提交

```bash
curl -X POST http://localhost:8083/api/v1/evidence/batch \
  -H "Content-Type: application/json" \
  -d '[
    {"eventId": "batch-001", "type": "AUDIT_LOG"},
    {"eventId": "batch-002", "type": "AUDIT_LOG"}
  ]'
```

## 智能合约部署

### 1. 编译智能合约

```bash
cd chaincode
go mod init evidence
go mod tidy
go build -o evidence
```

### 2. 部署到 Fabric 网络

```bash
# 安装链码
peer lifecycle chaincode install evidence.tar.gz

# 批准链码
peer lifecycle chaincode approveformyorg \
  --channelID omnitrust-channel \
  --name evidence \
  --version 1.0

# 提交链码定义
peer lifecycle chaincode commit \
  --channelID omnitrust-channel \
  --name evidence \
  --version 1.0
```

## 性能指标

| 指标 | 目标 | 说明 |
|------|------|------|
| 单次存证延迟 | ≤ 500ms | P99 延迟 |
| 并发 TPS | ≥ 100 | 取决于 Fabric 网络 |
| 批量提交 | 支持 | 提高吞吐量 |

## 安全特性

- ✅ 敏感数据不上链，仅存储哈希
- ✅ 使用 TLS 与 Fabric 节点通信
- ✅ 交易签名验证
- ✅ 访问控制

## 配置说明

### 环境变量

| 变量 | 默认值 | 说明 |
|------|--------|------|
| BLOCKCHAIN_ENABLED | true | 是否启用区块链 |
| FABRIC_CHANNEL | omnitrust-channel | Fabric 通道名称 |
| FABRIC_CHAINCODE | evidence | 链码名称 |
| ORG_NAME | Org1 | 组织名称 |
| ORG_MSP | Org1MSP | 组织 MSP |
| TLS_ENABLED | true | 是否启用 TLS |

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

访问 API 文档：http://localhost:8083/swagger-ui.html

## 注意事项

### 当前实现

当前实现使用内存模拟区块链，适用于开发和测试。

### 生产环境

生产环境需要：
1. 部署 Hyperledger Fabric 网络
2. 配置连接配置文件
3. 部署智能合约
4. 配置 TLS 证书

## 许可证

Copyright (c) 2024 OmniTrust Team
