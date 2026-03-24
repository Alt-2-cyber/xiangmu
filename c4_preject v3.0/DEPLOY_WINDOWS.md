# OmniTrust 安全平台 - Windows 11 部署指南

## 部署架构

```
┌─────────────────────────────────────────────────────────┐
│                    Windows 11 系统                       │
├─────────────────────────────────────────────────────────┤
│                                                         │
│  ┌──────────┐      ┌──────────────────────────────┐   │
│  │  Nginx   │──────│  前端静态文件 (Vue 3)        │   │
│  │  (端口80) │      └──────────────────────────────┘   │
│  └──────────┘                                          │
│       │                                                 │
│       ▼                                                 │
│  ┌──────────────────────────────────────────────────┐  │
│  │  API Gateway (Spring Cloud Gateway)              │  │
│  │  端口: 8080                                      │  │
│  └──────────────────────────────────────────────────┘  │
│       │                                                 │
│       ├──────────┬──────────┬──────────┬─────────┐    │
│       ▼          ▼          ▼          ▼         │    │
│  ┌────────┐ ┌────────┐ ┌────────┐ ┌────────┐   │    │
│  │Policy  │ │Block   │ │Alert   │ │Attack   │   │    │
│  │Manager │ │chain   │ │Service │ │Auto     │   │    │
│  │:8081   │ │:8082   │ │:8084   │ │:8083    │   │    │
│  └────────┘ └────────┘ └────────┘ └────────┘   │    │
│                                                 │    │
│  ┌─────────────────────────────────────────────┐│    │
│  │  Data Collector (gRPC) :8085                ││    │
│  └─────────────────────────────────────────────┘│    │
└─────────────────────────────────────────────────────┘
         │           │           │
         ▼           ▼           ▼
    ┌────────┐  ┌────────┐  ┌────────┐
    │ MySQL  │  │ Redis  │  │ Kafka  │
    │ :3306  │  │ :6379  │  │ :9092  │
    └────────┘  └────────┘  └────────┘
```

---

## 一、环境准备

### 1. 安装 Java 17 (JDK)

**下载地址**: https://adoptium.net/

1. 访问 Adoptium 网站
2. 选择 Temurin 17 (LTS)
3. 下载 Windows x64 版本 (.msi)
4. 双击安装,选择默认路径

**配置环境变量**:
```powershell
# 设置 JAVA_HOME
setx JAVA_HOME "C:\Program Files\Eclipse Adoptium\jdk-17.0.9.9-hotspot" /M

# 添加到 PATH
setx PATH "%PATH%;%JAVA_HOME%\bin" /M

# 验证安装
java -version
javac -version
```

### 2. 安装 Maven

**下载地址**: https://maven.apache.org/download.cgi

1. 下载 `apache-maven-3.9.6-bin.zip`
2. 解压到 `C:\Program Files\Apache\maven`

**配置环境变量**:
```powershell
# 设置 MAVEN_HOME
setx MAVEN_HOME "C:\Program Files\Apache\maven" /M

# 添加到 PATH
setx PATH "%PATH%;%MAVEN_HOME%\bin" /M

# 验证安装
mvn -version
```

**配置 Maven 镜像源** (加速下载):
编辑 `C:\Program Files\Apache\maven\conf\settings.xml`:
```xml
<mirrors>
  <mirror>
    <id>aliyun</id>
    <mirrorOf>central</mirrorOf>
    <name>Aliyun Maven Mirror</name>
    <url>https://maven.aliyun.com/repository/public</url>
  </mirror>
</mirrors>
```

### 3. 安装 Node.js 18

**下载地址**: https://nodejs.org/

1. 下载 LTS 版本 (18.x)
2. 双击安装,选择默认选项
3. 验证安装:
```powershell
node -v
npm -v
```

**配置 npm 镜像源**:
```powershell
npm config set registry https://registry.npmmirror.com
```

---

## 二、安装数据库和中间件

### 1. 安装 MySQL 8.0

**下载地址**: https://dev.mysql.com/downloads/installer/

1. 下载 MySQL Installer
2. 选择 "Custom" 安装类型
3. 选择 "MySQL Server 8.0"
4. 设置 root 密码
5. 完成安装

**创建数据库**:
```sql
-- 使用 MySQL Workbench 或命令行
mysql -u root -p

CREATE DATABASE policy_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'omnitrust'@'localhost' IDENTIFIED BY 'YourPassword123!';
GRANT ALL PRIVILEGES ON policy_db.* TO 'omnitrust'@'localhost';
FLUSH PRIVILEGES;
```

**配置 MySQL 服务**:
```powershell
# 启动 MySQL 服务
net start MySQL80

# 设置开机自启
sc config MySQL80 start= auto
```

### 2. 安装 Redis

**方式A: 使用 Memurai (推荐)**
- 下载地址: https://www.memurai.com/
- 安装后自动作为 Windows 服务运行

**方式B: 使用 Redis for Windows**
- 下载地址: https://github.com/tporadowski/redis/releases
- 下载 `.zip` 文件并解压到 `C:\Program Files\Redis`

**启动 Redis**:
```powershell
# 方式A: Memurai
net start Memurai

# 方式B: Redis for Windows
cd "C:\Program Files\Redis"
redis-server.exe redis.windows.conf

# 注册为服务
redis-server.exe --service-install redis.windows.conf --service-name Redis
net start Redis
```

**验证**:
```powershell
redis-cli ping
```

### 3. 安装 Kafka

**下载地址**: https://kafka.apache.org/downloads

1. 下载 `kafka_2.13-3.6.1.tgz`
2. 使用 7-Zip 解压到 `C:\Program Files\Kafka`

**配置 Kafka**:
编辑 `C:\Program Files\Kafka\config\server.properties`:
```properties
log.dirs=C:/ProgramData/Kafka/logs
```

**启动 Zookeeper 和 Kafka**:

创建启动脚本 `start-kafka.bat`:
```batch
@echo off
echo Starting Zookeeper...
start "Zookeeper" "C:\Program Files\Kafka\bin\windows\zookeeper-server-start.bat" "C:\Program Files\Kafka\config\zookeeper.properties"

timeout /t 10

echo Starting Kafka...
start "Kafka" "C:\Program Files\Kafka\bin\windows\kafka-server-start.bat" "C:\Program Files\Kafka\config\server.properties"

echo Kafka started successfully!
pause
```

**注册为 Windows 服务** (使用 NSSM):
1. 下载 NSSM: https://nssm.cc/download
2. 解压到 `C:\Program Files\nssm`
3. 安装服务:
```powershell
# 安装 Zookeeper 服务
nssm install Zookeeper "C:\Program Files\Kafka\bin\windows\zookeeper-server-start.bat" "C:\Program Files\Kafka\config\zookeeper.properties"
nssm start Zookeeper

# 安装 Kafka 服务
nssm install Kafka "C:\Program Files\Kafka\bin\windows\kafka-server-start.bat" "C:\Program Files\Kafka\config\server.properties"
nssm start Kafka
```

### 4. 安装 OPA (Open Policy Agent)

**下载地址**: https://openpolicyagent.org/downloads/latest/

1. 下载 `opa_windows_amd64.exe`
2. 重命名为 `opa.exe`
3. 移动到 `C:\Program Files\OPA\`

**启动 OPA**:
```powershell
# 创建 OPA 目录
New-Item -ItemType Directory -Path "C:\ProgramData\OPA" -Force

# 启动 OPA 服务
Start-Process "C:\Program Files\OPA\opa.exe" -ArgumentList "run --server --addr=:8181 C:\table\c4_preject\policy-manager\src\main\resources\opa" -NoNewWindow
```

**注册为 Windows 服务**:
```powershell
nssm install OPA "C:\Program Files\OPA\opa.exe" "run --server --addr=:8181 C:\table\c4_preject\policy-manager\src\main\resources\opa"
nssm start OPA
```

---

## 三、构建项目

### 1. 构建后端服务

```powershell
# 进入项目目录
cd d:\table\c4_preject

# 清理并构建
mvn clean install -DskipTests

# 构建完成后,JAR 文件位于:
# api-gateway\target\api-gateway-*.jar
# policy-manager\target\policy-manager-*.jar
# data-collector\target\data-collector-*.jar
# blockchain-service\target\blockchain-service-*.jar
# alert-service\target\alert-service-*.jar
# attack-automation\target\attack-automation-*.jar
```

### 2. 构建前端

```powershell
# 进入前端目录
cd d:\table\c4_preject\frontend

# 安装依赖
npm install

# 构建生产版本
npm run build

# 构建产物在 dist\ 目录
```

---

## 四、配置并启动服务

### 1. 创建启动脚本

创建 `d:\table\c4_preject\start-services.bat`:
```batch
@echo off
echo ========================================
echo OmniTrust 服务启动脚本
echo ========================================

set PROJECT_HOME=d:\table\c4_preject
set JAVA_OPTS=-Xms512m -Xmx1g -XX:+UseG1GC

echo.
echo [1/6] 启动 API Gateway...
start "API Gateway" java %JAVA_OPTS% -jar "%PROJECT_HOME%\api-gateway\target\api-gateway-1.0.0-SNAPSHOT.jar" --server.port=8080

timeout /t 10

echo [2/6] 启动 Policy Manager...
start "Policy Manager" java %JAVA_OPTS% -jar "%PROJECT_HOME%\policy-manager\target\policy-manager-1.0.0-SNAPSHOT.jar" --server.port=8081

timeout /t 10

echo [3/6] 启动 Data Collector...
start "Data Collector" java %JAVA_OPTS% -jar "%PROJECT_HOME%\data-collector\target\data-collector-1.0.0-SNAPSHOT.jar" --server.port=8085

timeout /t 10

echo [4/6] 启动 Blockchain Service...
start "Blockchain Service" java %JAVA_OPTS% -jar "%PROJECT_HOME%\blockchain-service\target\blockchain-service-1.0.0-SNAPSHOT.jar" --server.port=8082

timeout /t 10

echo [5/6] 启动 Alert Service...
start "Alert Service" java %JAVA_OPTS% -jar "%PROJECT_HOME%\alert-service\target\alert-service-1.0.0-SNAPSHOT.jar" --server.port=8084

timeout /t 10

echo [6/6] 启动 Attack Automation...
start "Attack Automation" java %JAVA_OPTS% -jar "%PROJECT_HOME%\attack-automation\target\attack-automation-1.0.0-SNAPSHOT.jar" --server.port=8083

echo.
echo ========================================
echo 所有服务启动完成!
echo ========================================
pause
```

### 2. 创建停止脚本

创建 `d:\table\c4_preject\stop-services.bat`:
```batch
@echo off
echo 停止所有 OmniTrust 服务...

taskkill /FI "WINDOWTITLE eq API Gateway*" /F
taskkill /FI "WINDOWTITLE eq Policy Manager*" /F
taskkill /FI "WINDOWTITLE eq Data Collector*" /F
taskkill /FI "WINDOWTITLE eq Blockchain Service*" /F
taskkill /FI "WINDOWTITLE eq Alert Service*" /F
taskkill /FI "WINDOWTITLE eq Attack Automation*" /F

echo 所有服务已停止
pause
```

### 3. 注册为 Windows 服务 (推荐)

使用 NSSM 将每个服务注册为 Windows 服务:

```powershell
# 下载并安装 NSSM
# https://nssm.cc/download

# 设置项目路径
$PROJECT_HOME = "d:\table\c4_preject"
$JAVA_OPTS = "-Xms512m -Xmx1g -XX:+UseG1GC"

# 注册 API Gateway
nssm install OmniTrust-APIGateway "C:\Program Files\Eclipse Adoptium\jdk-17.0.9.9-hotspot\bin\java.exe" "$JAVA_OPTS -jar $PROJECT_HOME\api-gateway\target\api-gateway-1.0.0-SNAPSHOT.jar --server.port=8080"
nssm set OmniTrust-APIGateway AppDirectory $PROJECT_HOME
nssm start OmniTrust-APIGateway

# 注册 Policy Manager
nssm install OmniTrust-PolicyManager "C:\Program Files\Eclipse Adoptium\jdk-17.0.9.9-hotspot\bin\java.exe" "$JAVA_OPTS -jar $PROJECT_HOME\policy-manager\target\policy-manager-1.0.0-SNAPSHOT.jar --server.port=8081"
nssm set OmniTrust-PolicyManager AppDirectory $PROJECT_HOME
nssm start OmniTrust-PolicyManager

# 注册其他服务类似...
```

---

## 五、配置 Nginx

### 1. 安装 Nginx

**下载地址**: https://nginx.org/en/download.html

1. 下载 `nginx-1.24.0.zip` (Stable version)
2. 解压到 `C:\nginx`

### 2. 部署前端静态文件

```powershell
# 复制前端构建文件
Copy-Item -Recurse -Force "d:\table\c4_preject\frontend\dist\*" "C:\nginx\html\"
```

### 3. 配置 Nginx

编辑 `C:\nginx\conf\nginx.conf`:
```nginx
worker_processes  1;

events {
    worker_connections  1024;
}

http {
    include       mime.types;
    default_type  application/octet-stream;

    sendfile        on;
    keepalive_timeout  65;

    # Gzip 压缩
    gzip  on;
    gzip_types text/plain text/css application/json application/javascript text/xml application/xml;

    # API Gateway 上游
    upstream api_gateway {
        server localhost:8080;
    }

    server {
        listen       80;
        server_name  localhost;

        # 前端静态文件
        location / {
            root   html;
            index  index.html index.htm;
            try_files $uri $uri/ /index.html;
        }

        # API 网关
        location /api/ {
            proxy_pass http://api_gateway/;
            proxy_set_header Host $host;
            proxy_set_header X-Real-IP $remote_addr;
            proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
            proxy_set_header X-Forwarded-Proto $scheme;
        }

        # WebSocket
        location /ws/ {
            proxy_pass http://api_gateway/ws/;
            proxy_http_version 1.1;
            proxy_set_header Upgrade $http_upgrade;
            proxy_set_header Connection "upgrade";
            proxy_set_header Host $host;
        }

        # 各微服务 (可选)
        location /policy/ {
            proxy_pass http://localhost:8081/;
        }

        location /blockchain/ {
            proxy_pass http://localhost:8082/;
        }

        location /alert/ {
            proxy_pass http://localhost:8084/;
        }

        error_page   500 502 503 504  /50x.html;
        location = /50x.html {
            root   html;
        }
    }
}
```

### 4. 启动 Nginx

```powershell
# 测试配置
cd C:\nginx
nginx -t

# 启动 Nginx
start nginx

# 或注册为服务
nssm install Nginx "C:\nginx\nginx.exe"
nssm start Nginx
```

**Nginx 管理命令**:
```powershell
# 重启
nginx -s reload

# 停止
nginx -s stop

# 退出
nginx -s quit
```

---

## 六、验证部署

### 1. 检查服务状态

```powershell
# 检查端口监听
netstat -ano | findstr ":80"
netstat -ano | findstr ":8080"
netstat -ano | findstr ":3306"
netstat -ano | findstr ":6379"
netstat -ano | findstr ":9092"
netstat -ano | findstr ":8181"

# 检查 Windows 服务
Get-Service | Where-Object {$_.Name -like "*OmniTrust*"}
```

### 2. 测试服务连接

```powershell
# 测试前端
curl http://localhost

# 测试 API Gateway
curl http://localhost:8080/actuator/health

# 测试 Policy Manager
curl http://localhost:8081/actuator/health

# 测试 MySQL
mysql -u omnitrust -p -e "SHOW DATABASES;"

# 测试 Redis
redis-cli ping

# 测试 OPA
curl http://localhost:8181/health
```

### 3. 查看日志

```powershell
# 查看 Nginx 日志
Get-Content C:\nginx\logs\access.log -Tail 50
Get-Content C:\nginx\logs\error.log -Tail 50

# 查看应用日志 (如果配置了日志文件)
Get-Content d:\table\c4_preject\logs\api-gateway.log -Tail 50
```

---

## 七、一键部署脚本

创建 `d:\table\c4_preject\deploy-windows.ps1`:

```powershell
# OmniTrust Windows 部署脚本
# 需要以管理员权限运行

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "OmniTrust Windows 部署脚本" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

$PROJECT_HOME = "d:\table\c4_preject"

# 步骤1: 构建后端
Write-Host "`n[步骤 1/4] 构建后端服务..." -ForegroundColor Yellow
Set-Location $PROJECT_HOME
mvn clean install -DskipTests

# 步骤2: 构建前端
Write-Host "`n[步骤 2/4] 构建前端..." -ForegroundColor Yellow
Set-Location "$PROJECT_HOME\frontend"
npm install
npm run build

# 步骤3: 部署前端到 Nginx
Write-Host "`n[步骤 3/4] 部署前端到 Nginx..." -ForegroundColor Yellow
Copy-Item -Recurse -Force "$PROJECT_HOME\frontend\dist\*" "C:\nginx\html\"

# 步骤4: 启动服务
Write-Host "`n[步骤 4/4] 启动服务..." -ForegroundColor Yellow

# 启动 Nginx
Start-Process "C:\nginx\nginx.exe" -WorkingDirectory "C:\nginx"

# 启动后端服务
$services = @(
    @{Name="API Gateway"; Port=8080; Jar="api-gateway\target\api-gateway-1.0.0-SNAPSHOT.jar"},
    @{Name="Policy Manager"; Port=8081; Jar="policy-manager\target\policy-manager-1.0.0-SNAPSHOT.jar"},
    @{Name="Data Collector"; Port=8085; Jar="data-collector\target\data-collector-1.0.0-SNAPSHOT.jar"},
    @{Name="Blockchain Service"; Port=8082; Jar="blockchain-service\target\blockchain-service-1.0.0-SNAPSHOT.jar"},
    @{Name="Alert Service"; Port=8084; Jar="alert-service\target\alert-service-1.0.0-SNAPSHOT.jar"},
    @{Name="Attack Automation"; Port=8083; Jar="attack-automation\target\attack-automation-1.0.0-SNAPSHOT.jar"}
)

foreach ($service in $services) {
    Write-Host "启动 $($service.Name)..." -ForegroundColor Green
    Start-Process "java" -ArgumentList "-Xms512m -Xmx1g -XX:+UseG1GC -jar `"$PROJECT_HOME\$($service.Jar)`" --server.port=$($service.Port)" -WindowStyle Hidden
    Start-Sleep -Seconds 5
}

Write-Host "`n========================================" -ForegroundColor Green
Write-Host "部署完成!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
Write-Host "`n访问地址: http://localhost" -ForegroundColor Cyan
```

---

## 八、服务管理

### 启动所有服务
```powershell
# 方式A: 使用启动脚本
.\start-services.bat

# 方式B: 使用 Windows 服务
Start-Service OmniTrust-*
```

### 停止所有服务
```powershell
# 方式A: 使用停止脚本
.\stop-services.bat

# 方式B: 使用 Windows 服务
Stop-Service OmniTrust-*
```

### 查看服务状态
```powershell
Get-Service | Where-Object {$_.Name -like "*OmniTrust*"}
```

---

## 九、常见问题

### 1. 端口被占用
```powershell
# 查看端口占用
netstat -ano | findstr ":8080"

# 结束占用进程
taskkill /PID <进程ID> /F
```

### 2. Java 环境变量未生效
```powershell
# 重新加载环境变量
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17.0.9.9-hotspot"
$env:Path += ";$env:JAVA_HOME\bin"

# 验证
java -version
```

### 3. MySQL 连接失败
```powershell
# 检查 MySQL 服务
Get-Service MySQL80

# 启动 MySQL
Start-Service MySQL80

# 测试连接
mysql -u root -p
```

### 4. Nginx 无法启动
```powershell
# 检查配置
cd C:\nginx
nginx -t

# 查看错误日志
Get-Content logs\error.log
```

---

## 十、防火墙配置

```powershell
# 开放端口 80 (HTTP)
New-NetFirewallRule -DisplayName "OmniTrust HTTP" -Direction Inbound -Protocol TCP -LocalPort 80 -Action Allow

# 开放端口 8080-8085 (API 服务)
New-NetFirewallRule -DisplayName "OmniTrust API" -Direction Inbound -Protocol TCP -LocalPort 8080-8085 -Action Allow

# 开放端口 3306 (MySQL)
New-NetFirewallRule -DisplayName "MySQL" -Direction Inbound -Protocol TCP -LocalPort 3306 -Action Allow
```

---

## 服务端口汇总

| 服务 | 端口 | 说明 |
|------|------|------|
| Nginx | 80 | 前端入口 |
| API Gateway | 8080 | API网关 |
| Policy Manager | 8081 | 策略管理 |
| Blockchain Service | 8082 | 区块链服务 |
| Attack Automation | 8083 | 攻防演练 |
| Alert Service | 8084 | 告警服务 |
| Data Collector | 8085 | 数据采集 |
| MySQL | 3306 | 数据库 |
| Redis | 6379 | 缓存 |
| Kafka | 9092 | 消息队列 |
| OPA | 8181 | 策略引擎 |

---

## 下一步

部署完成后:

1. 访问 `http://localhost` 查看前端控制台
2. 使用默认账号登录
3. 配置安全策略和规则
4. 根据需要调整 JVM 参数和数据库配置
