# OmniTrust 安全平台

智能安全运营中心 - 微服务架构

## 🏗️ 项目架构

```
OmniTrust Security Platform
├── frontend/              # Vue 3 前端控制台
├── api-gateway/           # API 网关 (Spring Cloud Gateway)
├── policy-manager/        # 策略管理服务 (OPA 集成)
├── blockchain-service/    # 区块链存证服务
├── attack-automation/     # 攻防演练服务
├── alert-service/         # 告警服务
└── docker-compose.yml     # Docker 编排配置
```

## 🚀 快速开始

### 方式 1：开发环境（推荐）

#### 1. 启动基础设施

```bash
# 启动 MySQL
docker run -d --name mysql \
  -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=policy_db \
  mysql:8.0

# 启动 Redis
docker run -d --name redis \
  -p 6379:6379 \
  redis:7-alpine

# 启动 Kafka (需要 Zookeeper)
docker run -d --name zookeeper \
  -p 2181:2181 \
  -e ZOOKEEPER_CLIENT_PORT=2181 \
  confluentinc/cp-zookeeper:7.4.0

docker run -d --name kafka \
  -p 9092:9092 \
  -e KAFKA_ZOOKEEPER_CONNECT=zookeeper:2181 \
  -e KAFKA_ADVERTISED_LISTENERS=PLAINTEXT://localhost:9092 \
  --link zookeeper \
  confluentinc/cp-kafka:7.4.0

# 启动 OPA
docker run -d --name opa \
  -p 8181:8181 \
  openpolicyagent/opa run --server
```

#### 2. 启动后端服务

```bash
# Policy Manager (端口 8081)
cd policy-manager
mvn spring-boot:run

# Blockchain Service (端口 8082)
cd ../blockchain-service
mvn spring-boot:run

# Attack Automation (端口 8083)
cd ../attack-automation
mvn spring-boot:run

# Alert Service (端口 8084)
cd ../alert-service
mvn spring-boot:run

# API Gateway (端口 8080)
cd ../api-gateway
mvn spring-boot:run
```

#### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
# 访问 http://localhost:3000
```

### 方式 2：Docker Compose（生产环境）

```bash
# 构建并启动所有服务
docker-compose up -d

# 查看日志
docker-compose logs -f

# 停止所有服务
docker-compose down
```

## 📋 服务端口

| 服务 | 端口 | 说明 |
|------|------|------|
| Frontend | 3000 (dev) / 80 (prod) | 前端控制台 |
| API Gateway | 8080 | API 网关 |
| Policy Manager | 8081 | 策略管理 |
| Blockchain Service | 8082 | 区块链存证 |
| Attack Automation | 8083 | 攻防演练 |
| Alert Service | 8084 | 告警服务 |
| MySQL | 3306 | 数据库 |
| Redis | 6379 | 缓存 |
| Kafka | 9092 | 消息队列 |
| OPA | 8181 | 策略引擎 |

## 🔑 默认账号

- **用户名**: admin
- **密码**: admin123

## 📊 功能模块

### 1. 仪表盘
- 实时攻击趋势图
- 告警级别分布
- 攻击类型统计
- 拦截率监控

### 2. 事件监控
- WebSocket 实时告警
- 告警筛选和处理
- 告警详情查看

### 3. 策略管理
- 策略 CRUD
- OPA 策略同步
- 版本管理

### 4. 区块链存证
- 存证查询
- 存证验证
- 交易追溯

### 5. 攻防演练
- 演练触发
- 报告查看
- 结果分析

## 🛠️ 技术栈

### 前端
- Vue 3 + TypeScript
- Element Plus
- ECharts
- Pinia + Vue Router

### 后端
- Spring Boot 3.2.3
- Spring Cloud Gateway
- Spring Data JPA
- WebSocket + Kafka

### 基础设施
- MySQL 8.0
- Redis 7
- Kafka
- OPA (Open Policy Agent)

## 📝 开发指南

### 前端开发

```bash
cd frontend
npm install          # 安装依赖
npm run dev          # 启动开发服务器
npm run build        # 构建生产版本
npm run preview      # 预览生产版本
```

### 后端开发

```bash
cd <service-name>
mvn clean install    # 构建项目
mvn spring-boot:run  # 启动服务
mvn test             # 运行测试
```

### API 测试

```bash
# 健康检查
curl http://localhost:8080/actuator/health

# 登录
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'

# 获取策略列表
curl http://localhost:8080/api/v1/policies \
  -H "Authorization: Bearer <token>"
```

## 🔧 配置说明

### JWT Secret Key

生产环境必须设置强密钥：

```bash
# 生成随机密钥
openssl rand -base64 32

# 设置环境变量
export JWT_SECRET="your-secret-key"
```

### 数据库配置

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/policy_db
    username: root
    password: root
```

### Redis 配置

```yaml
spring:
  redis:
    host: localhost
    port: 6379
```

## 🐛 故障排查

### 前端无法连接后端

检查 API Gateway 是否启动：
```bash
curl http://localhost:8080/actuator/health
```

### 数据库连接失败

检查 MySQL 是否启动：
```bash
docker ps | grep mysql
```

### WebSocket 连接失败

检查 Alert Service 是否启动：
```bash
curl http://localhost:8084/actuator/health
```

## 📚 文档

- [API 文档](./api-docs.md)
- [部署指南](./deployment.md)
- [开发指南](./development.md)

## 📄 License

MIT

## 👥 联系方式

- 项目地址: https://github.com/omnitrust/security-platform
- 问题反馈: https://github.com/omnitrust/security-platform/issues
