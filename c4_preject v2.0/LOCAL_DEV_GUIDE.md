# OmniTrust 本地开发指南（无 Docker）

## 🚀 快速启动方案

### 方案 A：使用 Docker Desktop（推荐）

1. **启动 Docker Desktop**
   - 打开 Docker Desktop 应用
   - 等待 Docker 引擎启动完成（右下角图标变绿）

2. **运行基础设施**
   ```powershell
   # MySQL
   docker run -d --name mysql -p 3306:3306 -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=policy_db mysql:8.0

   # Redis
   docker run -d --name redis -p 6379:6379 redis:7-alpine

   # OPA
   docker run -d --name opa -p 8181:8181 openpolicyagent/opa run --server
   ```

### 方案 B：本地安装（无需 Docker）

#### 1. 安装 MySQL 8.0

**下载安装：**
- 访问: https://dev.mysql.com/downloads/installer/
- 下载 MySQL Installer
- 安装 MySQL Server 8.0
- 设置 root 密码: root

**创建数据库：**
```sql
mysql -u root -p
CREATE DATABASE policy_db;
exit;
```

#### 2. 安装 Redis（Windows）

**方式 1：使用 WSL**
```bash
# 在 WSL 中
sudo apt update
sudo apt install redis-server
sudo service redis-server start
```

**方式 2：使用 Memurai（Windows 原生）**
- 访问: https://www.memurai.com/
- 下载并安装 Memurai（Redis 兼容）

**方式 3：跳过 Redis**
- 在 application.yml 中禁用 Redis 健康检查
- 限流功能将使用内存实现

#### 3. 安装 OPA

**下载：**
- 访问: https://www.openpolicyagent.org/docs/latest/#running-opa
- 下载 Windows 版本: opa_windows_amd64.exe
- 重命名为 `opa.exe`
- 放到 PATH 目录或项目根目录

**启动：**
```powershell
.\opa.exe run --server --addr=:8181
```

### 方案 C：最小化启动（仅核心功能）

**仅启动必要服务：**

1. **MySQL** - 必需（策略管理）
2. **OPA** - 可选（策略引擎，可跳过）
3. **Redis** - 可选（限流，可跳过）
4. **Kafka** - 可选（告警，可跳过）

## 📝 当前推荐方案

### 步骤 1：启动 Docker Desktop

1. 打开 Docker Desktop
2. 等待启动完成（约 1-2 分钟）
3. 验证：
   ```powershell
   docker --version
   docker ps
   ```

### 步骤 2：启动基础设施

```powershell
# MySQL
docker run -d --name mysql -p 3306:3306 `
  -e MYSQL_ROOT_PASSWORD=root `
  -e MYSQL_DATABASE=policy_db `
  mysql:8.0

# Redis
docker run -d --name redis -p 6379:6379 redis:7-alpine

# OPA
docker run -d --name opa -p 8181:8181 openpolicyagent/opa run --server
```

### 步骤 3：初始化数据库

```powershell
# 等待 MySQL 启动（约 30 秒）
Start-Sleep -Seconds 30

# 初始化数据库
cd d:\table\c4_preject\policy-manager
mysql -h 127.0.0.1 -u root -proot policy_db -e "source src/main/resources/init-mysql.sql"
```

### 步骤 4：启动后端服务

**终端 1 - Policy Manager：**
```powershell
cd d:\table\c4_preject\policy-manager
mvn spring-boot:run
```

**终端 2 - Blockchain Service：**
```powershell
cd d:\table\c4_preject\blockchain-service
mvn spring-boot:run
```

**终端 3 - Attack Automation：**
```powershell
cd d:\table\c4_preject\attack-automation
mvn spring-boot:run
```

**终端 4 - Alert Service：**
```powershell
cd d:\table\c4_preject\alert-service
mvn spring-boot:run
```

**终端 5 - API Gateway：**
```powershell
cd d:\table\c4_preject\api-gateway
mvn spring-boot:run
```

### 步骤 5：访问前端

前端已在运行：http://localhost:3000

默认账号：admin / admin123

## 🔧 故障排查

### Docker Desktop 无法启动

**解决方案：**
1. 重启计算机
2. 启用 WSL 2：
   ```powershell
   wsl --install
   ```
3. 重启 Docker Desktop

### MySQL 连接失败

**检查：**
```powershell
# 检查容器状态
docker ps | findstr mysql

# 查看日志
docker logs mysql

# 重启容器
docker restart mysql
```

### 端口被占用

**检查端口：**
```powershell
# 检查 3306 端口
netstat -ano | findstr :3306

# 检查 6379 端口
netstat -ano | findstr :6379

# 检查 8181 端口
netstat -ano | findstr :8181
```

**停止占用进程：**
```powershell
# 找到进程 PID
netstat -ano | findstr :3306
# 停止进程
taskkill /PID <pid> /F
```

## 📋 服务启动顺序

1. ✅ Docker Desktop
2. ✅ MySQL (3306)
3. ✅ Redis (6379) - 可选
4. ✅ OPA (8181) - 可选
5. ✅ Policy Manager (8081)
6. ✅ Blockchain Service (8082)
7. ✅ Attack Automation (8083)
8. ✅ Alert Service (8084)
9. ✅ API Gateway (8080)
10. ✅ Frontend (3000)

## 🎯 最小化启动（快速测试）

如果只想测试前端和基本功能：

```powershell
# 1. 启动 MySQL
docker run -d --name mysql -p 3306:3306 -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=policy_db mysql:8.0

# 2. 启动 API Gateway（会自动路由到各服务）
cd d:\table\c4_preject\api-gateway
mvn spring-boot:run

# 3. 访问前端
# http://localhost:3000
```

## 💡 提示

- 首次启动需要下载 Docker 镜像，可能需要几分钟
- MySQL 初始化需要约 30 秒
- 所有服务启动完成约需 5-10 分钟
- 建议使用 PowerShell 或 Windows Terminal
