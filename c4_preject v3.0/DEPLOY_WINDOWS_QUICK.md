# OmniTrust Windows 部署 - 快速指南

## 当前状态

- ✅ 前端构建成功 (`frontend/dist/`)
- ✅ Data Collector 服务构建成功
- ❌ 其他 5 个服务未构建 (父 POM 配置已修复)
- ❌ Nginx 未安装

---

## 一、完整构建步骤

### 步骤 1: 构建所有后端服务

```powershell
cd d:\table\c4_preject

# 方式 A: 使用构建脚本
.\build-all.bat

# 方式 B: 手动构建每个服务
cd api-gateway
mvn clean package -DskipTests
cd ..

cd policy-manager
mvn clean package -DskipTests
cd ..

cd data-collector
mvn clean package -DskipTests
cd ..

cd blockchain-service
mvn clean package -DskipTests
cd ..

cd alert-service
mvn clean package -DskipTests
cd ..

cd attack-automation
mvn clean package -DskipTests
cd ..
```

### 步骤 2: 验证 JAR 文件

```powershell
# 检查所有 JAR 文件是否生成
Get-ChildItem -Path "d:\table\c4_preject" -Recurse -Filter "*.jar" -Name | Where-Object { $_ -like "*target*" -and $_ -notlike "*original*" }
```

预期输出:
```
api-gateway\target\api-gateway-1.0.0.jar
policy-manager\target\policy-manager-1.0.0.jar
data-collector\target\data-collector-1.0.0-SNAPSHOT.jar
blockchain-service\target\blockchain-service-1.0.0.jar
alert-service\target\alert-service-1.0.0.jar
attack-automation\target\attack-automation-1.0.0.jar
```

---

## 二、安装和配置 Nginx

### 步骤 1: 下载 Nginx

1. 访问: https://nginx.org/en/download.html
2. 下载: `nginx-1.24.0.zip` (Stable version)
3. 解压到: `C:\nginx`

### 步骤 2: 部署前端文件

```powershell
# 创建 Nginx html 目录 (如果不存在)
New-Item -ItemType Directory -Path "C:\nginx\html" -Force

# 复制前端构建文件
Copy-Item -Recurse -Force "d:\table\c4_preject\frontend\dist\*" "C:\nginx\html\"
```

### 步骤 3: 配置 Nginx

创建配置文件 `C:\nginx\conf\nginx.conf`:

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

        error_page   500 502 503 504  /50x.html;
        location = /50x.html {
            root   html;
        }
    }
}
```

### 步骤 4: 启动 Nginx

```powershell
cd C:\nginx

# 测试配置
.\nginx.exe -t

# 启动 Nginx
start .\nginx.exe

# 或注册为 Windows 服务 (使用 NSSM)
nssm install Nginx "C:\nginx\nginx.exe"
nssm start Nginx
```

---

## 三、启动所有服务

### 方式 A: 使用启动脚本

```powershell
cd d:\table\c4_preject
.\start-services.bat
```

### 方式 B: 手动启动每个服务

```powershell
# 启动 API Gateway
Start-Process java -ArgumentList "-Xms512m -Xmx1g -jar d:\table\c4_preject\api-gateway\target\api-gateway-1.0.0.jar --server.port=8080"

# 启动 Policy Manager
Start-Process java -ArgumentList "-Xms512m -Xmx1g -jar d:\table\c4_preject\policy-manager\target\policy-manager-1.0.0.jar --server.port=8081"

# 启动 Data Collector
Start-Process java -ArgumentList "-Xms512m -Xmx1g -jar d:\table\c4_preject\data-collector\target\data-collector-1.0.0-SNAPSHOT.jar --server.port=8085"

# 启动 Blockchain Service
Start-Process java -ArgumentList "-Xms256m -Xmx512m -jar d:\table\c4_preject\blockchain-service\target\blockchain-service-1.0.0.jar --server.port=8082"

# 启动 Alert Service
Start-Process java -ArgumentList "-Xms256m -Xmx512m -jar d:\table\c4_preject\alert-service\target\alert-service-1.0.0.jar --server.port=8084"

# 启动 Attack Automation
Start-Process java -ArgumentList "-Xms256m -Xmx512m -jar d:\table\c4_preject\attack-automation\target\attack-automation-1.0.0.jar --server.port=8083"
```

---

## 四、验证部署

### 检查服务状态

```powershell
# 检查端口监听
netstat -ano | findstr ":80 "
netstat -ano | findstr ":8080 "
netstat -ano | findstr ":8081 "
netstat -ano | findstr ":8082 "
netstat -ano | findstr ":8083 "
netstat -ano | findstr ":8084 "
netstat -ano | findstr ":8085 "
```

### 测试服务连接

```powershell
# 测试前端
curl http://localhost

# 测试 API Gateway
curl http://localhost:8080/actuator/health

# 测试 Policy Manager
curl http://localhost:8081/actuator/health
```

---

## 五、服务端口汇总

| 服务 | 端口 | JAR 文件 | 说明 |
|------|------|----------|------|
| Nginx | 80 | - | 前端静态文件服务 |
| API Gateway | 8080 | api-gateway-1.0.0.jar | API 网关 |
| Policy Manager | 8081 | policy-manager-1.0.0.jar | 策略管理 |
| Blockchain Service | 8082 | blockchain-service-1.0.0.jar | 区块链服务 |
| Attack Automation | 8083 | attack-automation-1.0.0.jar | 攻防演练 |
| Alert Service | 8084 | alert-service-1.0.0.jar | 告警服务 |
| Data Collector | 8085 | data-collector-1.0.0-SNAPSHOT.jar | 数据采集 |

---

## 六、常见问题

### 问题 1: 端口被占用

```powershell
# 查看端口占用
netstat -ano | findstr ":8080"

# 结束占用进程
taskkill /PID <进程ID> /F
```

### 问题 2: JAR 文件找不到

```powershell
# 检查 JAR 文件是否存在
Test-Path "d:\table\c4_preject\api-gateway\target\api-gateway-1.0.0.jar"

# 如果不存在,重新构建
cd d:\table\c4_preject\api-gateway
mvn clean package -DskipTests
```

### 问题 3: Nginx 无法启动

```powershell
# 检查配置
cd C:\nginx
.\nginx.exe -t

# 查看错误日志
Get-Content .\logs\error.log
```

---

## 七、停止服务

```powershell
# 停止所有 Java 服务
.\stop-services.bat

# 停止 Nginx
cd C:\nginx
.\nginx.exe -s stop
```

---

## 八、一键部署命令汇总

```powershell
# 1. 构建所有服务
cd d:\table\c4_preject
.\build-all.bat

# 2. 安装 Nginx (手动下载并解压到 C:\nginx)

# 3. 部署前端
Copy-Item -Recurse -Force "d:\table\c4_preject\frontend\dist\*" "C:\nginx\html\"

# 4. 启动 Nginx
cd C:\nginx
start .\nginx.exe

# 5. 启动后端服务
cd d:\table\c4_preject
.\start-services.bat

# 6. 访问应用
# 浏览器打开: http://localhost
```

---

## 访问地址

- **前端**: http://localhost
- **API Gateway**: http://localhost:8080
- **Policy Manager**: http://localhost:8081
