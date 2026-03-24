# OmniTrust Windows 部署 - 最终步骤

## 已修复的问题

1. ✅ 父 POM 模块配置 - 添加了所有 6 个服务模块
2. ✅ 前端 TypeScript 类型错误 - 修复了 7 个类型错误
3. ✅ alert-service 编译错误 - 创建了 AlertRepository 接口
4. ✅ start-services.bat 编码问题 - 重新创建了正确编码的脚本

---

## 一、完整构建步骤

### 步骤 1: 构建所有后端服务

```powershell
cd d:\table\c4_preject
.\build-all.bat
```

预期输出:
```
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  XX.XXX s
```

### 步骤 2: 验证 JAR 文件

```powershell
# 检查所有 JAR 文件
Get-ChildItem -Path "d:\table\c4_preject" -Recurse -Filter "*.jar" |
    Where-Object { $_.FullName -like "*target*" -and $_.Name -notlike "*original*" } |
    Select-Object FullName
```

预期输出:
```
d:\table\c4_preject\api-gateway\target\api-gateway-1.0.0.jar
d:\table\c4_preject\policy-manager\target\policy-manager-1.0.0.jar
d:\table\c4_preject\data-collector\target\data-collector-1.0.0-SNAPSHOT.jar
d:\table\c4_preject\blockchain-service\target\blockchain-service-1.0.0.jar
d:\table\c4_preject\alert-service\target\alert-service-1.0.0.jar
d:\table\c4_preject\attack-automation\target\attack-automation-1.0.0.jar
```

---

## 二、安装和配置 Nginx

### 步骤 1: 下载 Nginx

1. 访问: https://nginx.org/en/download.html
2. 下载: `nginx-1.24.0.zip` (Stable version)
3. 解压到: `C:\nginx`

### 步骤 2: 部署前端文件

```powershell
# 创建目录
New-Item -ItemType Directory -Path "C:\nginx\html" -Force

# 复制前端文件
Copy-Item -Recurse -Force "d:\table\c4_preject\frontend\dist\*" "C:\nginx\html\"
```

### 步骤 3: 配置 Nginx

创建文件 `C:\nginx\conf\nginx.conf`:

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

    gzip  on;
    gzip_types text/plain text/css application/json application/javascript text/xml application/xml;

    upstream api_gateway {
        server localhost:8080;
    }

    server {
        listen       80;
        server_name  localhost;

        location / {
            root   html;
            index  index.html index.htm;
            try_files $uri $uri/ /index.html;
        }

        location /api/ {
            proxy_pass http://api_gateway/;
            proxy_set_header Host $host;
            proxy_set_header X-Real-IP $remote_addr;
            proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        }

        location /ws/ {
            proxy_pass http://api_gateway/ws/;
            proxy_http_version 1.1;
            proxy_set_header Upgrade $http_upgrade;
            proxy_set_header Connection "upgrade";
        }
    }
}
```

### 步骤 4: 启动 Nginx

```powershell
cd C:\nginx
.\nginx.exe -t    # 测试配置
start .\nginx.exe  # 启动
```

---

## 三、启动所有服务

### 方式 A: 使用启动脚本

```powershell
cd d:\table\c4_preject
.\start-services.bat
```

### 方式 B: 手动启动

```powershell
# API Gateway (端口 8080)
Start-Process java -ArgumentList "-Xms512m -Xmx1g -XX:+UseG1GC -jar d:\table\c4_preject\api-gateway\target\api-gateway-1.0.0.jar --server.port=8080"

# Policy Manager (端口 8081)
Start-Process java -ArgumentList "-Xms512m -Xmx1g -XX:+UseG1GC -jar d:\table\c4_preject\policy-manager\target\policy-manager-1.0.0.jar --server.port=8081"

# Data Collector (端口 8085)
Start-Process java -ArgumentList "-Xms512m -Xmx1g -XX:+UseG1GC -jar d:\table\c4_preject\data-collector\target\data-collector-1.0.0-SNAPSHOT.jar --server.port=8085"

# Blockchain Service (端口 8082)
Start-Process java -ArgumentList "-Xms256m -Xmx512m -XX:+UseG1GC -jar d:\table\c4_preject\blockchain-service\target\blockchain-service-1.0.0.jar --server.port=8082"

# Alert Service (端口 8084)
Start-Process java -ArgumentList "-Xms256m -Xmx512m -XX:+UseG1GC -jar d:\table\c4_preject\alert-service\target\alert-service-1.0.0.jar --server.port=8084"

# Attack Automation (端口 8083)
Start-Process java -ArgumentList "-Xms256m -Xmx512m -XX:+UseG1GC -jar d:\table\c4_preject\attack-automation\target\attack-automation-1.0.0.jar --server.port=8083"
```

---

## 四、验证部署

### 检查端口

```powershell
netstat -ano | findstr ":80 :8080 :8081 :8082 :8083 :8084 :8085"
```

### 测试服务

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

| 服务 | 端口 | JAR 文件 |
|------|------|----------|
| Nginx | 80 | - |
| API Gateway | 8080 | api-gateway-1.0.0.jar |
| Policy Manager | 8081 | policy-manager-1.0.0.jar |
| Blockchain Service | 8082 | blockchain-service-1.0.0.jar |
| Attack Automation | 8083 | attack-automation-1.0.0.jar |
| Alert Service | 8084 | alert-service-1.0.0.jar |
| Data Collector | 8085 | data-collector-1.0.0-SNAPSHOT.jar |

---

## 六、停止服务

```powershell
# 停止所有 Java 服务
taskkill /F /IM java.exe

# 停止 Nginx
cd C:\nginx
.\nginx.exe -s stop
```

---

## 七、一键部署命令

```powershell
# 1. 构建所有服务
cd d:\table\c4_preject
.\build-all.bat

# 2. 部署前端到 Nginx
Copy-Item -Recurse -Force "d:\table\c4_preject\frontend\dist\*" "C:\nginx\html\"

# 3. 启动 Nginx
cd C:\nginx
start .\nginx.exe

# 4. 启动后端服务
cd d:\table\c4_preject
.\start-services.bat

# 5. 访问应用
# 浏览器打开: http://localhost
```

---

## 访问地址

- **前端**: http://localhost
- **API Gateway**: http://localhost:8080
- **Policy Manager**: http://localhost:8081
