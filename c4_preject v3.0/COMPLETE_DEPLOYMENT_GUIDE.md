# OmniTrust 安全平台 - 完整部署指南

## ✅ 部署状态

- ✅ 前端: http://localhost:3000
- ✅ 5 个后端服务运行中
- ✅ MySQL 已安装 (phpstudy_pro)
- ✅ Memurai (Redis) 已安装
- ✅ Kafka 已安装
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
| Memurai (Redis) | 6379 | ⏳ |
| Zookeeper | 2181 | ⏳ |
| Kafka | 9092 | ⏳ |

---

## 三、验证命令

### 验证 Memurai (Redis)
```powershell
& "C:\Program Files\Memurai\memurai-cli.exe" ping
```

### 验证端口
```powershell
netstat -ano | findstr ":6379"   # Redis
netstat -ano | findstr ":2181"   # Zookeeper
netstat -ano | findstr ":9092"   # Kafka
netstat -ano | findstr ":8084"   # Alert Service
```

---

## 四、访问地址

- **前端**: http://localhost:3000
- **仪表盘**: http://localhost:3000/dashboard
- **策略管理**: http://localhost:3000/policies
- **攻防演练**: http://localhost:3000/attacks

---

## 五、创建的脚本

1. `start-infrastructure.bat` - 启动 Redis + Zookeeper + Kafka
2. `start-alert-service.bat` - 启动 Alert Service
3. `verify-infrastructure.bat` - 验证所有服务
4. `start-services.bat` - 启动所有后端服务
5. `build-all.bat` - 构建所有服务

---

## 六、配置说明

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

## 七、故障排除

### Alert Service 启动失败
1. 确保 Memurai 正在运行
2. 确保 Zookeeper 正在运行
3. 确保 Kafka 正在运行
4. 检查端口 8084 是否被占用

### 前端无法访问后端
1. 确保 API Gateway 正在运行 (端口 8080)
2. 刷新浏览器页面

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
- Kafka 3.x
