# OmniTrust 部署问题解决方案

## 问题 1: 前端端口冲突

### 原因
您使用 phpstudy_pro 的 Nginx 占用了 80 端口,导致前端无法访问。

### 解决方案

**方式 A: 使用 Vite 开发服务器 (推荐)**

```powershell
# 启动前端开发服务器 (端口 3000)
cd d:\table\c4_preject\frontend
npm run dev
```

访问地址: http://localhost:3000

**方式 B: 修改 phpstudy_pro 的 Nginx 端口**

1. 打开 phpstudy_pro
2. 找到 Nginx 配置
3. 修改监听端口为 8080 或其他端口
4. 重启 Nginx
5. 然后使用 OmniTrust 的 Nginx (端口 80)

**方式 C: 使用其他端口部署前端**

修改 `C:\nginx\conf\nginx.conf`:
```nginx
server {
    listen       8888;  # 改为其他端口
    server_name  localhost;
    ...
}
```

然后访问: http://localhost:8888

---

## 问题 2: Policy Manager 登录失败

### 原因
Policy Manager 没有实现登录功能,显示的登录框可能是浏览器缓存或其他原因。

### 解决方案

Policy Manager 是一个 REST API 服务,不提供登录界面。正确的访问方式:

**方式 A: 通过 API Gateway 访问**

```
http://localhost:8080/api/policies
```

**方式 B: 直接访问 API**

```
http://localhost:8081/api/policies
http://localhost:8081/api-docs
http://localhost:8081/swagger-ui.html
```

**方式 C: 通过前端访问**

前端已经集成了 Policy Manager 的管理界面:
```
http://localhost:3000/policies
```

---

## 问题 3: 其他服务 404 错误

### 原因
这些服务是 REST API 服务,不提供根路径 (`/`) 的页面。

### 解决方案

**Blockchain Service (8082)**
```
# API 端点
http://localhost:8082/api/blockchain/records
http://localhost:8082/api/blockchain/verify
http://localhost:8082/actuator/health
```

**Attack Automation (8083)**
```
# API 端点
http://localhost:8083/api/attacks/reports
http://localhost:8083/api/attacks/trigger
http://localhost:8083/actuator/health
```

**Alert Service (8084)**
```
# API 端点
http://localhost:8084/api/alerts
http://localhost:8084/api/alerts/statistics
http://localhost:8084/actuator/health
```

**Data Collector (8085)**
```
# API 端点
http://localhost:8085/actuator/health
# gRPC 服务 (不提供 HTTP 接口)
```

---

## 正确的访问方式

### 1. 前端界面 (推荐)

```powershell
# 启动前端开发服务器
cd d:\table\c4_preject\frontend
npm run dev
```

访问: http://localhost:3000

前端界面包含所有功能:
- 仪表盘: http://localhost:3000/
- 告警管理: http://localhost:3000/alerts
- 策略管理: http://localhost:3000/policies
- 攻防演练: http://localhost:3000/attacks

### 2. API 文档

```
# Policy Manager API 文档
http://localhost:8081/swagger-ui.html

# API Gateway 健康检查
http://localhost:8080/actuator/health
```

### 3. 直接 API 调用

```powershell
# 获取策略列表
curl http://localhost:8081/api/policies

# 获取告警列表
curl http://localhost:8084/api/alerts

# 获取演练报告
curl http://localhost:8083/api/attacks/reports
```

---

## 完整启动流程

### 步骤 1: 启动后端服务

```powershell
cd d:\table\c4_preject
.\start-services.bat
```

### 步骤 2: 启动前端

```powershell
cd d:\table\c4_preject\frontend
npm run dev
```

### 步骤 3: 访问应用

浏览器打开: http://localhost:3000

---

## 服务端口和功能说明

| 服务 | 端口 | 类型 | 访问方式 |
|------|------|------|----------|
| 前端 | 3000 | Web UI | http://localhost:3000 |
| API Gateway | 8080 | REST API | http://localhost:8080/api/* |
| Policy Manager | 8081 | REST API | http://localhost:8081/api/policies |
| Blockchain Service | 8082 | REST API | http://localhost:8082/api/blockchain/* |
| Attack Automation | 8083 | REST API | http://localhost:8083/api/attacks/* |
| Alert Service | 8084 | REST API | http://localhost:8084/api/alerts |
| Data Collector | 8085 | gRPC | 内部服务 |

---

## 常见问题

### Q: 为什么访问服务根路径显示 404?

A: 这些是 REST API 服务,只提供 API 端点,不提供 Web 页面。请通过前端界面或 API 端点访问。

### Q: 如何查看所有可用的 API?

A: 访问 Swagger 文档: http://localhost:8081/swagger-ui.html

### Q: 前端如何连接后端?

A: 前端通过 API Gateway (端口 8080) 连接所有后端服务,配置在 `vite.config.ts` 中。

### Q: 如何修改服务端口?

A: 修改各服务的 `application.yml` 或启动时传入参数:
```powershell
java -jar service.jar --server.port=新端口
```

---

## 测试命令

```powershell
# 测试所有服务健康状态
curl http://localhost:8080/actuator/health
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
curl http://localhost:8083/actuator/health
curl http://localhost:8084/actuator/health
curl http://localhost:8085/actuator/health

# 测试 API
curl http://localhost:8081/api/policies
curl http://localhost:8084/api/alerts
```
