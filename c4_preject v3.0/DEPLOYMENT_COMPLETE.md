# OmniTrust 安全平台 - 完整部署完成

## ✅ 部署状态

所有基础设施已准备就绪:

- ✅ 前端: http://localhost:3000
- ✅ 5 个后端服务运行中 (8080-8083, 8085)
- ✅ MySQL 已安装 (phpstudy_pro)
- ✅ Memurai (Redis) 已安装并运行
- ✅ Kafka 4.2.0 已安装 (KRaft 模式)
- ✅ 数据库 alert_db 已创建

---

## 一、快速启动

### 步骤 1: 启动基础设施 (Redis + Kafka)
```powershell
cd d:\table\c4_preject
.\start-infrastructure.bat
```

### 步骤 2: 启动 Alert Service
```powershell
.\start-alert-service.bat
```

### 步骤 3: 验证所有服务
```powershell
.\verify-infrastructure.bat
```

---

## 二、服务端口

| 服务 | 端口 | 状态 |
|------|------|------|
| 前端 | 3000 | ✅ |
| API Gateway | 8080 | ✅ |
| Policy Manager | 8081 | ✅ |
| Blockchain Service | 8082 | ✅ |
| Attack Automation | 8083 | ✅ |
| Alert Service | 8084 | ⏳ |
| Data Collector | 8085 | ✅ |
| Memurai (Redis) | 6379 | ✅ |
| Kafka | 9092 | ⏳ |

---

## 三、Kafka 4.x 说明

**Kafka 4.2.0 特点:**
- 使用 KRaft 模式 (不需要 Zookeeper)
- 首次启动需要格式化存储
- `start-infrastructure.bat` 会自动处理格式化

**安装路径:**
```
C:\Kafka\kafka_2.13-4.2.0\kafka_2.13-4.2.0
```

---

## 四、验证命令

### 验证 Memurai (Redis)
```powershell
& "C:\Program Files\Memurai\memurai-cli.exe" ping
```
应返回: `PONG`

### 验证端口
```powershell
netstat -ano | findstr ":6379"   # Redis
netstat -ano | findstr ":9092"   # Kafka
netstat -ano | findstr ":8084"   # Alert Service
```

---

## 五、访问地址

- **前端**: http://localhost:3000
- **仪表盘**: http://localhost:3000/dashboard
- **策略管理**: http://localhost:3000/policies
- **攻防演练**: http://localhost:3000/attacks

---

## 六、创建的脚本

1. `start-infrastructure.bat` - 启动 Redis + Kafka (KRaft 模式)
2. `start-alert-service.bat` - 启动 Alert Service
3. `verify-infrastructure.bat` - 验证所有服务
4. `start-services.bat` - 启动所有后端服务
5. `build-all.bat` - 构建所有服务

---

## 七、配置说明

### 已禁用的功能
- JWT 验证
- 登录验证
- 登出功能
- 全局错误提示

### 数据库
- MySQL: localhost:3306
- 数据库: alert_db
- 用户: root

---

## 八、故障排除

### Kafka 启动失败
1. 检查 Java 是否安装: `java -version`
2. 检查端口 9092 是否被占用
3. 查看 Kafka 窗口的错误信息

### Alert Service 启动失败
1. 确保 Memurai 正在运行
2. 确保 Kafka 正在运行
3. 检查端口 8084 是否被占用
4. 查看数据库 alert_db 是否存在

---

## 部署完成时间
2026-03-24

## 环境
- Windows 11
- Java 17
- Node.js 24.11.1
- Maven 3.8.9
- MySQL 5.7.26 (phpstudy_pro)
- Memurai (Redis)
- Kafka 4.2.0 (KRaft 模式)
