# OmniTrust RTM（需求-架构-接口-KPI 可追踪矩阵）

**文档版本**：V1.0  
**日期**：2026-03-23

| 需求ID | 需求描述 | 架构模块 | 关键接口 | 验收KPI | 验证方式 |
|---|---|---|---|---|---|
| R-001 | 识别并阻断 SQL 注入 | `ai-inference` + `policy-manager` + `api-gateway` | `InferenceService.Predict` / `PolicyService.Decide` | 准确率 >= 99.5%，误报 <= 0.1% | 离线数据集 + 线上灰度A/B |
| R-002 | 识别并阻断 XSS | `ai-inference` + `policy-manager` + `api-gateway` | `InferenceService.Predict` / `PolicyService.Decide` | 准确率 >= 99.5%，误报 <= 0.1% | OWASP样本+业务流量回放 |
| R-003 | 支持 SSRF/Prompt 注入检测 | `ai-inference` + `policy-manager` | `Predict` / `/api/v1/policies` | 检出率 >= 95% | 对抗样本回归 |
| R-004 | 0-Day 异常前置拦截 | `ai-inference` + `attack-automation` + 沙箱 | `/api/v1/attack/trigger` | 0-Day拦截 >= 95% | 攻防演练 + 异常模拟 |
| R-005 | 可疑请求动态沙箱验证 | `attack-automation` | 内部调度API | 误引流 <= 0.5% | 沙箱稳定性压测 |
| R-006 | 策略自动下发与回滚 | `policy-manager` + `OPA` | `/api/v1/policies` | 下发 <= 3s，回滚 <= 1min | 灰度发布演练 |
| R-007 | 关键告警实时通知 | `alert-service` + 前端 | `/ws/alerts` | 告警触达 <= 10s | E2E链路测试 |
| R-008 | 事件不可篡改审计 | `blockchain-service` + Fabric | `/api/v1/evidence` | 关键告警上链覆盖 100% | 抽样核验 txId |
| R-009 | 多节点策略一致性同步 | `blockchain-service` + `policy-manager` | 链上事件订阅接口 | 同步延迟 <= 5s | 多节点一致性测试 |
| R-010 | 云原生低侵入采集 | `data-collector` + eBPF/Sidecar | `DataService.Collect` | 采集丢失率 < 0.01% | 压测 + 数据对账 |
| R-011 | 平台高可用 | 全链路 | N/A | 月可用性 >= 99.95% | SRE可用性报表 |
| R-012 | 性能可控 | 推理链路 + 网关 | 全链路 | P99额外时延 <= 10ms | 压测（峰值流量） |
