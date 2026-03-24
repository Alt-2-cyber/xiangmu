# 安装 Redis 和 Kafka 指南

## 一、MySQL 状态
✅ MySQL 已安装 (phpstudy_pro 的 MySQL 5.7.26)

---

## 二、安装 Redis

### 方式 A: 使用 Memurai (推荐,Windows 原生)

1. **下载 Memurai**
   - 访问: https://www.memurai.com/
   - 下载 Memurai Developer Edition
   - 双击安装

2. **启动 Memurai**
   ```powershell
   # 安装后会自动作为 Windows 服务启动
   # 或手动启动:
   net start Memurai
   ```

3. **验证**
   ```powershell
   redis-cli ping
   # 应返回: PONG
   ```

### 方式 B: 使用 Redis for Windows

1. **下载 Redis**
   - 访问: https://github.com/tporadowski/redis/releases
   - 下载最新版本的 ZIP 文件 (如 Redis-x64-5.0.14.1.zip)

2. **解压**
   ```powershell
   # 解压到 C:\Redis
   Expand-Archive -Path "Redis-x64-5.0.14.1.zip" -DestinationPath "C:\Redis"
   ```

3. **启动 Redis**
   ```powershell
   cd C:\Redis
   .\redis-server.exe redis.windows.conf
   ```

4. **注册为 Windows 服务**
   ```powershell
   cd C:\Redis
   .\redis-server.exe --service-install redis.windows.conf --service-name Redis
   net start Redis
   ```

5. **验证**
   ```powershell
   .\redis-cli.exe ping
   # 应返回: PONG
   ```

---

## 三、安装 Kafka

### 方式 A: 使用 Docker (推荐)

如果您有 Docker:
```powershell
# 启动 Zookeeper
docker run -d --name zookeeper -p 2181:2181 wurstmeister/zookeeper

# 启动 Kafka
docker run -d --name kafka -p 9092:9092 --link zookeeper:zookeeper wurstmeister/kafka
```

### 方式 B: 直接安装

1. **下载 Kafka**
   - 访问: https://kafka.apache.org/downloads
   - 下载 Scala 2.13 版本 (如 kafka_2.13-3.6.1.tgz)

2. **解压**
   ```powershell
   # 使用 7-Zip 或其他工具解压到 C:\Kafka
   ```

3. **配置 Kafka**
   
   编辑 `C:\Kafka\config\zookeeper.properties`:
   ```properties
   dataDir=C:/Kafka/data/zookeeper
   clientPort=2181
   ```

   编辑 `C:\Kafka\config\server.properties`:
   ```properties
   broker.id=0
   listeners=PLAINTEXT://:9092
   log.dirs=C:/Kafka/data/kafka-logs
   zookeeper.connect=localhost:2181
   ```

4. **创建数据目录**
   ```powershell
   New-Item -ItemType Directory -Path "C:\Kafka\data\zookeeper" -Force
   New-Item -ItemType Directory -Path "C:\Kafka\data\kafka-logs" -Force
   ```

5. **启动 Zookeeper**
   ```powershell
   Start-Process -FilePath "C:\Kafka\bin\windows\zookeeper-server-start.bat" -ArgumentList "C:\Kafka\config\zookeeper.properties" -WorkingDirectory "C:\Kafka"
   ```

6. **启动 Kafka** (等待 Zookeeper 启动后)
   ```powershell
   Start-Sleep -Seconds 10
   Start-Process -FilePath "C:\Kafka\bin\windows\kafka-server-start.bat" -ArgumentList "C:\Kafka\config\server.properties" -WorkingDirectory "C:\Kafka"
   ```

---

## 四、创建 Alert Service 数据库

```powershell
# 使用 phpstudy_pro 的 MySQL
mysql -u root -p

# 在 MySQL 中执行:
CREATE DATABASE IF NOT EXISTS alert_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'omnitrust'@'localhost' IDENTIFIED BY 'omnitrust123';
GRANT ALL PRIVILEGES ON alert_db.* TO 'omnitrust'@'localhost';
GRANT ALL PRIVILEGES ON policy_db.* TO 'omnitrust'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

---

## 五、启动 Alert Service

```powershell
cd d:\table\c4_preject

# 设置环境变量
$env:DB_HOST = "localhost"
$env:DB_PORT = "3306"
$env:DB_NAME = "alert_db"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "root"  # 您的 MySQL root 密码
$env:REDIS_HOST = "localhost"
$env:REDIS_PORT = "6379"
$env:KAFKA_BOOTSTRAP_SERVERS = "localhost:9092"

# 启动 Alert Service
Start-Process -FilePath "java" -ArgumentList "-Xms256m", "-Xmx512m", "-XX:+UseG1GC", "-jar", "alert-service\target\alert-service-1.0.0.jar", "--server.port=8084"
```

---

## 六、验证安装

### 验证 Redis
```powershell
redis-cli ping
# 应返回: PONG
```

### 验证 Kafka
```powershell
# 创建测试主题
C:\Kafka\bin\windows\kafka-topics.bat --create --topic test --bootstrap-server localhost:9092 --partitions 1 --replication-factor 1

# 列出主题
C:\Kafka\bin\windows\kafka-topics.bat --list --bootstrap-server localhost:9092
```

### 验证 Alert Service
```powershell
# 等待 10 秒后测试
Start-Sleep -Seconds 10
curl http://localhost:8084/actuator/health
```

---

## 七、一键启动脚本

创建 `start-infrastructure.bat`:

```batch
@echo off
echo ========================================
echo Starting Infrastructure Services
echo ========================================

echo.
echo [1/3] Starting Redis...
net start Redis 2>nul || net start Memurai 2>nul || echo Redis not installed as service

echo.
echo [2/3] Starting Zookeeper...
start "Zookeeper" C:\Kafka\bin\windows\zookeeper-server-start.bat C:\Kafka\config\zookeeper.properties

echo Waiting 10 seconds for Zookeeper...
timeout /t 10

echo.
echo [3/3] Starting Kafka...
start "Kafka" C:\Kafka\bin\windows\kafka-server-start.bat C:\Kafka\config\server.properties

echo.
echo ========================================
echo Infrastructure services started!
echo ========================================
echo.
echo Redis: localhost:6379
echo Zookeeper: localhost:2181
echo Kafka: localhost:9092
echo.
pause
```

---

## 八、快速安装命令汇总

### 安装 Redis (使用 Chocolatey)
```powershell
# 如果有 Chocolatey
choco install redis-64 -y
```

### 安装 Kafka (使用 Chocolatey)
```powershell
# Kafka 没有 Chocolatey 包,需要手动安装
```

---

## 推荐安装顺序

1. ✅ MySQL - 已安装 (phpstudy_pro)
2. ⏳ Redis - 安装 Memurai 或 Redis for Windows
3. ⏳ Kafka - 手动安装或使用 Docker
4. ⏳ 创建数据库
5. ⏳ 启动 Alert Service
