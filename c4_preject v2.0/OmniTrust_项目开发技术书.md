# OmniTrust 项目开发技术书

**版本**：V1.0  
**日期**：2026-03-23  
**作者**：技术架构组

---

## 目录

1. [项目概述](#1-项目概述)
2. [总体架构](#2-总体架构)
3. [技术栈选型](#3-技术栈选型)
4. [微服务模块设计](#4-微服务模块设计)
5. [核心功能实现](#5-核心功能实现)
6. [数据流与接口设计](#6-数据流与接口设计)
7. [安全设计](#7-安全设计)
8. [容器化部署方案](#8-容器化部署方案)
9. [开发与测试指南](#9-开发与测试指南)
10. [运维与监控](#10-运维与监控)
11. [未来扩展](#11-未来扩展)
12. [附录](#12-附录)

---

## 1. 项目概述

OmniTrust 是一个多模态 AI 驱动的区块链化云原生应用保护平台。它融合了多模态 AI（语义理解、图像/音频分析）、区块链（不可篡改存证、去中心化策略同步）和云原生技术（Kubernetes、eBPF），为现代应用提供智能、可信、主动的安全防护。

### 1.1 核心目标

- **智能防御**：利用 AI 语义理解识别 SQL 注入、XSS、0-Day 攻击及 AIGC 内容风险。
- **主动对抗**：内置自动化攻防系统，实现防御策略的自进化。
- **可信溯源**：通过区块链固化安全事件，满足司法审计要求。
- **云原生亲和**：以低侵入方式集成至 Kubernetes 环境，支持弹性伸缩。

### 1.2 适用场景

- AIGC 应用内容合规防护
- 金融云核心交易保护
- 混合云统一安全策略同步
- 供应链 0-Day 漏洞防御

---

## 2. 总体架构

OmniTrust 采用分层微服务架构，自上而下分为：

- **接入层**：基于 eBPF 和 Service Mesh 的多模态数据采集。
- **决策层**：AI 安全引擎（语义WAF、威胁狩猎、0-Day预测、自动化攻防）。
- **执行层**：策略引擎（OPA）、沙箱隔离器、自动化响应。
- **区块链层**：Hyperledger Fabric 联盟链，提供存证与策略同步。
- **控制平面**：统一 API 网关、配置中心、监控告警。

`./images/overview.png`（注：实际文档中可插入 ASCII 图或示意图）

---

## 3. 技术栈选型

| 组件 | 技术选型 | 选型理由 |
|-----|---------|---------|
| 后端语言 | Java 17 + Spring Boot 3.x | 企业级成熟度、稳定性、丰富的生态（Spring Cloud、数据访问、安全） |
| 微服务框架 | Spring Cloud + Spring Cloud Gateway | 服务注册、配置管理、网关路由、负载均衡 |
| 数据采集 | Netty / Spring WebFlux（响应式） | 高并发处理 eBPF 数据流 |
| AI 推理 | DJL（Deep Java Library）+ Python 混合服务 | Java 生态内轻量推理，复杂模型通过 gRPC 调用 Python 服务 |
| 区块链 | Hyperledger Fabric Java SDK | 官方支持，与 Spring 集成良好，适合企业联盟链场景 |
| 策略引擎 | Open Policy Agent (OPA) + Java 客户端 | 声明式策略，动态决策，与云原生生态融合 |
| 前端 | Vue 3 + TypeScript + Element Plus | 现代化、组件丰富、开发效率高 |
| 桌面封装 | Electron | 将 Web 应用打包为跨平台桌面应用 |
| 消息中间件 | Apache Kafka | 高吞吐、持久化，解耦数据采集与处理 |
| 向量数据库 | Milvus | 存储特征向量，支持相似度检索 |
| 时序数据库 | TimescaleDB / Prometheus | 存储监控指标与攻击事件时序数据 |
| 容器化 | Docker + Docker Compose（开发） | 环境一致性，后续可平滑迁移至 Kubernetes |
| 可观测性 | Micrometer + Prometheus + Grafana + ELK | 指标、日志、链路追踪全覆盖 |

---

## 4. 微服务模块设计

将 OmniTrust 拆分为以下独立微服务，每个服务独立开发、部署、扩展。

| 服务名称 | 核心职责 | 技术栈 |
|---------|---------|--------|
| data-collector | 接收 eBPF 探针、Sidecar 代理的多模态数据，写入 Kafka | Spring WebFlux, Kafka, gRPC |
| ai-inference | 加载 AI 模型，提供推理 API（语义检测、0-Day 预测） | DJL（或 Python Flask + gRPC） |
| policy-manager | 维护安全策略，与 OPA 集成，管理黑白名单、限流规则 | Spring Boot, OPA Java Client, Redis |
| blockchain-service | 与 Hyperledger Fabric 交互，提交存证哈希，监听链上策略变更 | Fabric Java SDK, Spring Boot |
| attack-automation | 调度红队 AI 生成攻击样本，在沙箱中执行，收集结果供蓝队优化 | Spring Boot, Quartz, Docker API |
| alert-service | 聚合告警，提供实时通知（WebSocket、邮件、钉钉） | Spring Boot, WebSocket, Reactor |
| api-gateway | 统一入口，认证鉴权，路由转发 | Spring Cloud Gateway, JWT |
| frontend | 管理控制台，可视化展示攻击态势、策略配置、区块链存证 | Vue 3, Axios, ECharts |

---

## 5. 核心功能实现

### 5.1 智能 WAF（语义级 SQL/XSS 防御）

- **技术**：DJL 加载 BERT 微调模型，对 HTTP 载荷进行意图分类。
- **流程**：
  1. 数据采集服务将 HTTP 请求内容（URL、Body、Header）通过 gRPC 发送至 ai-inference 服务。
  2. ai-inference 服务调用模型进行推理，返回是否为恶意（置信度）。
  3. 若判定为恶意，策略管理器查询 OPA 决定阻断动作（是否阻断、是否上链）。
  4. 告警通过 alert-service 推送前端，并将证据哈希提交至 blockchain-service。

### 5.2 多模态 AI 自动化攻防

- **红队 AI（低级）**：使用 GAN 或变异算法生成对抗样本（SQL 变异、图像扰动、Prompt 注入），通过攻击自动化服务在沙箱中执行。
- **蓝队 AI（高级）**：分析攻击成功日志，更新模型训练数据（由 ai-inference 服务负责重训练），并自动调整 OPA 策略。
- **闭环**：攻击自动化服务定期触发演练，结果上链，形成"攻击-防御-进化"的持续优化。

### 5.3 0-Day 检测与攻击前拦截

- **行为基线学习**：利用图神经网络（GNN）在 Java 中可通过 DJL 调用预训练模型，学习微服务调用链的"正常"模式。训练数据来自 data-collector 的历史数据。
- **实时检测**：ai-inference 服务对实时流数据计算偏离度，异常得分超过阈值则标记为可疑。
- **动态沙箱**：可疑请求被重定向至沙箱（由 attack-automation 服务管理），在隔离环境执行并观察行为。若确认恶意，通过 eBPF 内核级阻断原始请求（通过 data-collector 的 gRPC 接口下发指令）。

### 5.4 区块链可信存证

- **存证内容**：攻击事件摘要（时间、类型、源 IP、请求指纹）、模型决策哈希、策略变更记录。
- **上链流程**：
  1. 各服务将需要存证的数据通过 gRPC 发送至 blockchain-service。
  2. blockchain-service 计算 SHA-256 哈希，调用 Fabric 智能合约的 put 方法。
  3. 合约将哈希与时间戳写入链上账本，返回交易 ID。
  4. 本地数据库存储交易 ID 与原始数据的映射，供审计查询。

### 5.5 策略同步

- 策略变更（如新增黑名单）通过 policy-manager 服务写入 OPA 和 Redis。
- 同时调用 blockchain-service 将策略内容哈希上链，并发布链上事件。
- 其他节点监听到链上事件后，从区块链拉取最新策略，更新本地 OPA 实例，实现全网策略一致。

---

## 6. 数据流与接口设计

### 6.1 数据流

```
[ eBPF探针 ] --> gRPC --> [ data-collector ] --> Kafka --> [ ai-inference ]
[ Sidecar  ] --> HTTP --> [ data-collector ] --> Kafka --> [ attack-automation ]
                                                                  |
                                                                  v
[ policy-manager ] <-- gRPC -- [ ai-inference ] --> [ blockchain-service ]
        |                               |
        v                               v
[ OPA ]                         [ 告警服务 ] --> [ 前端 ]
```

### 6.2 关键接口

| 服务 | 接口 | 方法 | 说明 |
|-----|------|------|------|
| api-gateway | /api/v1/events | POST | 接收外部事件（如第三方告警） |
| data-collector | pb.DataService/Collect | gRPC | eBPF 探针上报数据 |
| ai-inference | pb.InferenceService/Predict | gRPC | 请求 AI 推理 |
| policy-manager | /api/v1/policies | GET | 获取当前策略 |
| blockchain-service | /api/v1/evidence | POST | 提交存证 |
| attack-automation | /api/v1/attack/trigger | POST | 手动触发攻防演练 |
| alert-service | /ws/alerts | WS | 实时告警推送 |

---

## 7. 安全设计

- **认证授权**：API 网关使用 JWT，对接企业内部身份系统（OAuth2/LDAP）。
- **数据加密**：敏感数据（如用户请求内容）在传输中使用 TLS；存储时对个人身份信息加密。
- **权限控制**：基于角色的访问控制（RBAC），不同角色（管理员、审计员、普通用户）拥有不同权限。
- **区块链隐私**：仅存储证据哈希，不上链原始数据；利用 Fabric 的私有数据集合保护敏感信息。
- **安全加固**：容器镜像使用非 root 用户运行，定期扫描漏洞。

---

## 8. 容器化部署方案

### 8.1 基础镜像选择

| 服务类型 | 基础镜像 | 备注 |
|---------|---------|------|
| Spring Boot | openjdk:17-jre-slim | 使用分层构建减小体积 |
| Python AI | python:3.10-slim | 安装必要的科学计算库 |
| 前端静态资源 | nginx:alpine | 轻量级 HTTP 服务器 |
| 区块链节点 | hyperledger/fabric-peer | 官方镜像 |
| 数据库 | postgres:15 | 官方镜像 |
| Kafka | bitnami/kafka:latest | 社区常用 |

### 8.2 Docker Compose 编排（开发环境）

项目根目录下提供 docker-compose.yml，一键启动所有服务。示例片段：

```yaml
version: '3.8'
services:
  postgres:
    image: postgres:15
    environment:
      POSTGRES_DB: omnitrust
      POSTGRES_USER: admin
      POSTGRES_PASSWORD: secret
    volumes:
      - pgdata:/var/lib/postgresql/data
    networks:
      - omnitrust

  kafka:
    image: bitnami/kafka:latest
    environment:
      KAFKA_CFG_ZOOKEEPER_CONNECT: zookeeper:2181
    networks:
      - omnitrust

  data-collector:
    build: ./data-collector
    ports:
      - "8081:8080"
    depends_on:
      - kafka
    environment:
      SPRING_PROFILES_ACTIVE: docker
      KAFKA_BOOTSTRAP_SERVERS: kafka:9092
    networks:
      - omnitrust

  # ... 其他服务
```

### 8.3 生产环境部署

- 使用 Kubernetes 集群，每个微服务对应 Deployment + Service。
- 使用 Helm 管理配置，支持多环境（开发/测试/生产）。
- 持久化存储使用 PersistentVolumeClaim（PVC）。
- 使用 Ingress 暴露前端和 API 网关。

### 8.4 镜像构建优化

- 采用多阶段构建，减少最终镜像大小。
- 将依赖层（如 Maven 下载的 jar 包）与代码层分离，利用 Docker 缓存加速构建。
- 示例 Spring Boot Dockerfile：

```dockerfile
FROM openjdk:17-jdk-slim AS builder
COPY target/*.jar app.jar
RUN java -Djarmode=layertools -jar app.jar extract

FROM openjdk:17-jre-slim
COPY --from=builder dependencies/ ./
COPY --from=builder spring-boot-loader/ ./
COPY --from=builder snapshot-dependencies/ ./
COPY --from=builder application/ ./
ENTRYPOINT ["java", "org.springframework.boot.loader.JarLauncher"]
```

---

## 9. 开发与测试指南

### 9.1 开发环境搭建

- **IDE**：IntelliJ IDEA（推荐 Ultimate）或 VS Code。
- **JDK**：OpenJDK 17。
- **Maven**：3.6+。
- **Docker**：用于运行依赖服务（数据库、Kafka 等）。
- **Git**：代码版本管理。

### 9.2 模块构建

每个微服务独立 Maven 项目，父 POM 统一管理依赖版本。
构建命令：`mvn clean package`。

### 9.3 单元测试

- 使用 JUnit 5 + Mockito 进行单元测试。
- 使用 TestContainers 测试与数据库、Kafka 的集成。

### 9.4 集成测试

- 使用 Docker Compose 启动完整环境，通过 RestAssured 或 Spring Cloud Contract 进行 API 测试。
- 自动化攻防模块需在沙箱中测试，可使用 Docker-in-Docker 方式模拟隔离环境。

---

## 10. 运维与监控

### 10.1 日志收集

- 所有容器日志输出到 stdout，由 Docker 日志驱动收集。
- 生产环境使用 Filebeat 将日志发送至 Elasticsearch，通过 Kibana 查看。

### 10.2 指标监控

- 集成 Micrometer，暴露 Prometheus 端点。
- Prometheus 抓取指标，Grafana 展示仪表盘（如请求量、延迟、AI 推理耗时、区块链交易成功率）。

### 10.3 告警规则

- 定义 Prometheus 告警规则（如 AI 推理延迟 > 200ms 持续 5 分钟）。
- 通过 Alertmanager 发送到钉钉/企业微信/邮件。

### 10.4 链路追踪

- 使用 SkyWalking 或 Zipkin，通过 Spring Cloud Sleuth 自动注入 Trace ID，便于排查跨服务调用问题。

---

## 11. 未来扩展

- **支持更多 AI 模型**：引入多模态大模型（如 LLaVA）处理图像/视频内容。
- **跨链互操作**：支持与以太坊等公链交互，实现跨组织可信审计。
- **Serverless 支持**：将部分功能（如 AI 推理）迁移到 Serverless 架构，降低成本。
- **多云部署**：通过 Kubernetes Federation 实现跨云统一管理。

---

## 12. 附录

### 12.1 参考文档

- Spring Boot 官方文档
- DJL 用户指南
- Hyperledger Fabric Java SDK
- Open Policy Agent 文档
- Docker 最佳实践

### 12.2 术语表

| 术语 | 说明 |
|-----|------|
| eBPF | 扩展伯克利数据包过滤器，允许在内核中运行沙箱程序，用于高性能网络监控和安全。 |
| Service Mesh | 微服务间通信的基础设施层，如 Istio。 |
| OPA | 开源策略引擎，用于统一策略声明和执行。 |
| 红队/蓝队 | 红队模拟攻击者，蓝队负责防御，通过对抗提升安全性。 |
