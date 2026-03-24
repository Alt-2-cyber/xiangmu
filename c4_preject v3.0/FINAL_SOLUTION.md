# OmniTrust 部署问题完整解决方案

## 当前状态

### 正常运行的服务:
- ✅ API Gateway (8080)
- ✅ Policy Manager (8081)
- ✅ Blockchain Service (8082)
- ✅ Attack Automation (8083)
- ✅ Data Collector (8085)

### 有问题的服务:
- ❌ Alert Service (8084) - 未启动
- ❌ 前端 (3000) - 一直在加载

---

## 问题 1: Alert Service 未启动

### 原因
Alert Service 依赖以下服务:
- MySQL (数据库: alert_db)
- Redis
- Kafka

### 解决方案

**方式 A: 启动依赖服务 (推荐)**

1. **MySQL** - 您已经使用 phpstudy_pro 的 MySQL
2. **Redis** - 需要安装和启动
3. **Kafka** - 需要安装和启动

**方式 B: 禁用 Alert Service 的数据库依赖**

修改 `alert-service/src/main/resources/application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:h2:mem:alert_db
    driver-class-name: org.h2.Driver
  jpa:
    hibernate:
      ddl-auto: create-drop
  autoconfigure:
    exclude:
      - org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration
```

**方式 C: 暂时不启动 Alert Service**

Alert Service 主要用于告警通知,不影响核心功能。

---

## 问题 2: 前端一直在加载

### 原因
前端需要登录验证,但后端没有认证服务。

### 已修复
已修改 `frontend/src/stores/user.ts`,跳过登录验证。

### 解决方案

**步骤 1: 清除浏览器缓存**

1. 打开浏览器开发者工具 (F12)
2. 进入 Application -> Storage
3. 点击 "Clear site data"
4. 刷新页面

**步骤 2: 重启前端**

```powershell
# 停止当前前端 (Ctrl+C)
cd d:\table\c4_preject\frontend
npm run dev
```

**步骤 3: 访问前端**

浏览器打开: http://localhost:3000

---

## 完整启动流程

### 步骤 1: 启动后端服务

```powershell
cd d:\table\c4_preject
.\start-services.bat
```

### 步骤 2: 手动启动 Alert Service (可选)

如果需要 Alert Service:

```powershell
# 先启动 Redis
redis-server

# 再启动 Alert Service
cd d:\table\c4_preject
start "Alert Service" java -Xms256m -Xmx512m -XX:+UseG1GC -jar "alert-service\target\alert-service-1.0.0.jar" --server.port=8084
```

### 步骤 3: 启动前端

```powershell
cd d:\table\c4_preject\frontend
npm run dev
```

### 步骤 4: 访问应用

浏览器打开: http://localhost:3000

---

## 服务依赖关系

```
┌─────────────────────────────────────────────────────────┐
│                    前端 (3000)                          │
└─────────────────────────────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────────┐
│                 API Gateway (8080)                      │
└─────────────────────────────────────────────────────────┘
                          │
        ┌─────────────────┼─────────────────┐
        ▼                 ▼                 ▼
┌──────────────┐  ┌──────────────┐  ┌──────────────┐
│ Policy Mgr   │  │ Blockchain   │  │ Attack Auto  │
│   (8081)     │  │   (8082)     │  │   (8083)     │
└──────────────┘  └──────────────┘  └──────────────┘
        │
        ▼
┌──────────────┐
│    MySQL     │
│   (3306)     │
└──────────────┘

┌──────────────┐
│ Alert Svc    │ ← 需要 MySQL + Redis + Kafka
│   (8084)     │
└──────────────┘

┌──────────────┐
│ Data Coll    │
│   (8085)     │
└──────────────┘
```

---

## 快速测试命令

```powershell
# 测试所有服务
Write-Host "Testing services..." -ForegroundColor Cyan

$services = @(
    @{Name="API Gateway"; Port=8080},
    @{Name="Policy Manager"; Port=8081},
    @{Name="Blockchain Service"; Port=8082},
    @{Name="Attack Automation"; Port=8083},
    @{Name="Alert Service"; Port=8084},
    @{Name="Data Collector"; Port=8085}
)

foreach ($service in $services) {
    try {
        $response = Invoke-WebRequest -Uri "http://localhost:$($service.Port)/actuator/health" -TimeoutSec 2
        Write-Host "$($service.Name) ($($service.Port)): OK" -ForegroundColor Green
    } catch {
        Write-Host "$($service.Name) ($($service.Port)): FAILED" -ForegroundColor Red
    }
}
```

---

## 常见问题

### Q: 前端还是一直在加载怎么办?

A: 
1. 清除浏览器缓存
2. 打开开发者工具 (F12) 查看 Console 是否有错误
3. 检查 Network 标签,看哪个请求卡住了

### Q: Alert Service 启动失败怎么办?

A: 
1. 检查 MySQL 是否运行: `mysql -u root -p`
2. 检查 Redis 是否运行: `redis-cli ping`
3. 检查 Kafka 是否运行
4. 查看 Alert Service 日志

### Q: 如何查看服务日志?

A: 
每个服务都在独立的命令行窗口运行,查看对应窗口的输出即可。

---

## 当前可用的功能

即使没有 Alert Service,以下功能仍然可用:

1. **仪表盘** - http://localhost:3000/dashboard
2. **策略管理** - http://localhost:3000/policies
3. **区块链存证** - http://localhost:3000/evidences
4. **攻防演练** - http://localhost:3000/attacks

告警功能需要 Alert Service 支持。

---

## 下一步

1. **清除浏览器缓存**
2. **重启前端**: `cd frontend && npm run dev`
3. **访问**: http://localhost:3000

如果前端仍然有问题,请打开浏览器开发者工具 (F12) 并告诉我 Console 中的错误信息。
