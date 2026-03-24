# OmniTrust 技术设计说明书（研发版）

**文档版本**：V1.1  
**日期**：2026-03-23  
**适用对象**：架构、后端、算法、SRE、安全、测试

---

## 1. 技术目标与非功能要求

### 技术目标

- 支持多模态安全检测（首期文本/请求语义，后续扩展图像/音频）。
- 建立“采集→推理→策略→执行→上链”实时闭环。
- 支持红蓝对抗自动化与模型持续优化。

### 非功能要求（NFR）

- 可用性 >= 99.95%
- 推理链路 P99 增量时延 <= 10ms
- 告警到达 <= 10s
- 安全事件可追溯性 100%

---

## 2. 总体架构

```mermaid
graph LR
A[eBPF/Sidecar/Mesh] --> B[data-collector]
B --> C[Kafka]
C --> D[ai-inference]
D --> E[policy-manager]
E --> F[OPA]
D --> G[alert-service]
D --> H[blockchain-service]
E --> H
G --> I[frontend]
```

---

## 3. 微服务拆分与职责

| 服务 | 职责 | 栈 |
|---|---|---|
| data-collector | 多源数据接入与标准化，写入 Kafka | Spring WebFlux / gRPC / Kafka |
| ai-inference | 模型推理、异常评分、模型版本管理 | Java(DJL)+Python(gRPC) |
| policy-manager | 策略决策、OPA交互、黑白名单 | Spring Boot / OPA / Redis |
| blockchain-service | 证据哈希上链、交易回执、链上订阅 | Fabric Java SDK |
| attack-automation | 红蓝演练编排、沙箱调度、结果回流 | Spring Boot / Quartz |
| alert-service | 告警聚合、通知、订阅推送 | WebSocket / Reactor |
| api-gateway | 统一入口、鉴权、限流、路由 | Spring Cloud Gateway |
| frontend | 管理控制台与态势展示 | Vue3 + TS |

---

## 4. 核心流程设计

### 4.1 语义WAF流程

1. `data-collector` 接收请求元数据与载荷片段（脱敏后）。
2. `ai-inference` 返回 `{label, score, reason, modelVersion}`。
3. `policy-manager` 结合 OPA 与上下文做最终动作。
4. 动作执行（放行/阻断/限流/隔离），同时触发告警与存证。

### 4.2 0-Day前置拦截流程

1. 基于调用链与时序特征计算异常分值。
2. 超阈值流量引流到沙箱验证。
3. 恶意确认后下发全局阻断策略并同步信誉。

### 4.3 上链存证流程

1. 事件摘要标准化（不含隐私原文）。
2. SHA-256 计算哈希。
3. Fabric 合约写入 `hash + timestamp + type + refId`。
4. 返回 `txId` 与本地审计记录绑定。

---

## 5. 数据模型与数据字典（示例）

### 5.1 安全事件 `security_event`

- `event_id`：UUID
- `event_type`：SQLI/XSS/SSRF/PromptInjection/Anomaly
- `source_ip`：字符串（可脱敏）
- `payload_fingerprint`：哈希
- `ai_score`：0~1
- `action`：ALLOW/BLOCK/SANDBOX
- `model_version`：字符串
- `created_at`：时间戳
- `tx_id`：链上交易ID（可空）

### 5.2 策略对象 `policy_rule`

- `rule_id`
- `rule_type`（blacklist/ratelimit/isolation）
- `condition`（OPA 表达式）
- `priority`
- `status`
- `updated_by`
- `updated_at`

---

## 6. 接口设计（最小可用集）

### 6.1 gRPC（内部）

- `DataService.Collect(CollectRequest) returns (CollectReply)`
- `InferenceService.Predict(PredictRequest) returns (PredictReply)`
- `PolicyService.Decide(DecideRequest) returns (DecideReply)`

### 6.2 REST（管理面）

- `POST /api/v1/evidence`：提交存证
- `GET /api/v1/policies`：查询策略
- `POST /api/v1/attack/trigger`：触发演练
- `GET /api/v1/events`：事件检索（支持过滤）

### 6.3 统一返回格式

- `code`、`message`、`data`、`traceId`、`timestamp`

---

## 7. 安全设计

- **鉴权**：Gateway + JWT/OAuth2，服务间 mTLS。
- **授权**：RBAC（管理员/审计员/运维/只读）。
- **数据保护**：敏感字段脱敏、传输 TLS、静态加密。
- **供应链安全**：镜像签名、漏洞扫描、SBOM。
- **模型安全**：模型包签名校验、输入防越狱过滤、对抗训练。
- **区块链隐私**：仅上链摘要哈希，原始数据留在受控域。

---

## 8. 部署设计

### 8.1 开发环境（Docker Compose）

- 快速启动：PostgreSQL、Kafka、各微服务、前端。
- 目标：本地联调与接口回归。

### 8.2 生产环境（Kubernetes）

- 每服务：`Deployment + Service + HPA`
- 配置管理：`ConfigMap + Secret`
- 流量入口：`Ingress + Gateway`
- 存储：`PVC`（日志、审计、模型缓存）
- 灰度：`Argo Rollouts`（可选）

---

## 9. 可观测性与运维

- **Metrics**：Micrometer -> Prometheus -> Grafana
- **Logs**：stdout -> ELK
- **Trace**：Sleuth/OpenTelemetry -> Zipkin/SkyWalking
- **核心监控项**：推理耗时、阻断命中率、误报率、链上提交成功率、策略同步延迟

---

## 10. 测试策略与验收用例模板

### 10.1 测试分层

- 单元测试：JUnit5 + Mockito
- 集成测试：Testcontainers（Kafka/Postgres）
- 端到端：Compose/K8s 环境回归
- 安全测试：渗透测试 + 对抗样本测试

### 10.2 验收用例模板（示例）

- 用例ID：SEC-WAF-001
- 前置条件：策略版本 `vX`
- 输入：SQL 注入变体请求
- 期望：`action=BLOCK`，告警产生，`txId` 非空
- 验收标准：命中率、时延、可追溯完整性

---

## 11. 研发计划与分工（建议）

- 架构组：接口规范、事件模型、链路治理
- 平台组：collector/policy/gateway/alert
- 算法组：推理服务、特征工程、模型迭代
- 区块链组：合约、链上事件、审计映射
- QA/SRE：自动化测试、压测、可观测体系

---

## 12. 附录（建议补充）

- API 详细定义（OpenAPI/gRPC proto）
- OPA 策略示例库
- 合约接口说明
- 合规映射矩阵（等保/GDPR -> 控制点 -> 证据）
