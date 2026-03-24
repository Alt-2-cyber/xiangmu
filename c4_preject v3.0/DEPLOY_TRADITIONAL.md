# OmniTrust 安全平台 - 传统部署指南 (不使用 Docker)

## 部署架构

```
┌─────────────────────────────────────────────────────────┐
│                    阿里云服务器                          │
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

## 一、服务器要求

### 推荐配置
- **实例类型**: ecs.c6.2xlarge (8核16GB)
- **操作系统**: Alibaba Cloud Linux 3 或 CentOS 7.9
- **系统盘**: 100GB SSD
- **带宽**: 10Mbps

### 最低配置 (测试环境)
- **实例类型**: ecs.c6.xlarge (4核8GB)
- **系统盘**: 50GB SSD

---

## 二、环境准备

### 1. 更新系统
```bash
sudo yum update -y
sudo yum groupinstall -y "Development Tools"
sudo yum install -y wget curl git vim net-tools
```

### 2. 安装 Java 17
```bash
sudo yum install -y java-17-openjdk java-17-openjdk-devel
java -version
```

### 3. 安装 Maven
```bash
wget https://dlcdn.apache.org/maven/maven-3/3.9.6/binaries/apache-maven-3.9.6-bin.tar.gz -P /opt
sudo tar -xzf /opt/apache-maven-3.9.6-bin.tar.gz -C /opt
sudo ln -sf /opt/apache-maven-3.9.6 /opt/maven

# 配置环境变量
echo 'export MAVEN_HOME=/opt/maven' | sudo tee -a /etc/profile
echo 'export PATH=$MAVEN_HOME/bin:$PATH' | sudo tee -a /etc/profile
source /etc/profile

mvn -version
```

### 4. 安装 Node.js 18
```bash
curl -fsSL https://rpm.nodesource.com/setup_18.x | sudo bash -
sudo yum install -y nodejs
node -v
npm -v
```

---

## 三、安装数据库和中间件

### 1. 安装 MySQL 8.0
```bash
# 添加 MySQL 源
sudo rpm -Uvh https://dev.mysql.com/get/mysql80-community-release-el7-3.noarch.rpm

# 安装 MySQL
sudo yum install -y mysql-community-server

# 启动 MySQL
sudo systemctl enable mysqld
sudo systemctl start mysqld

# 获取临时密码
TEMP_PASSWORD=$(sudo grep 'temporary password' /var/log/mysqld.log | awk '{print $NF}')
echo "临时密码: ${TEMP_PASSWORD}"

# 登录并修改密码
mysql -uroot -p"${TEMP_PASSWORD}" --connect-expired-password

# 在 MySQL 中执行:
ALTER USER 'root'@'localhost' IDENTIFIED BY 'YourNewPassword123!';
CREATE DATABASE policy_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'omnitrust'@'localhost' IDENTIFIED BY 'YourNewPassword123!';
GRANT ALL PRIVILEGES ON policy_db.* TO 'omnitrust'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

### 2. 安装 Redis
```bash
sudo yum install -y epel-release
sudo yum install -y redis

# 配置 Redis
sudo sed -i 's/^# requirepass.*/requirepass YourRedisPassword123/' /etc/redis.conf
sudo sed -i 's/^maxmemory.*/maxmemory 512mb/' /etc/redis.conf

# 启动 Redis
sudo systemctl enable redis
sudo systemctl start redis

# 验证
redis-cli ping
```

### 3. 安装 Kafka
```bash
# 下载 Kafka
wget https://archive.apache.org/dist/kafka/3.6.1/kafka_2.13-3.6.1.tgz -P /opt
sudo tar -xzf /opt/kafka_2.13-3.6.1.tgz -C /opt
sudo ln -sf /opt/kafka_2.13-3.6.1 /opt/kafka

# 创建 Zookeeper 服务
sudo tee /etc/systemd/system/zookeeper.service > /dev/null <<EOF
[Unit]
Description=Apache Zookeeper
After=network.target

[Service]
Type=simple
ExecStart=/opt/kafka/bin/zookeeper-server-start.sh /opt/kafka/config/zookeeper.properties
Restart=on-failure

[Install]
WantedBy=multi-user.target
EOF

# 创建 Kafka 服务
sudo tee /etc/systemd/system/kafka.service > /dev/null <<EOF
[Unit]
Description=Apache Kafka
After=network.target zookeeper.service

[Service]
Type=simple
ExecStart=/opt/kafka/bin/kafka-server-start.sh /opt/kafka/config/server.properties
Restart=on-failure

[Install]
WantedBy=multi-user.target
EOF

# 启动服务
sudo systemctl daemon-reload
sudo systemctl enable zookeeper kafka
sudo systemctl start zookeeper
sleep 10
sudo systemctl start kafka
```

### 4. 安装 OPA (Open Policy Agent)
```bash
sudo wget https://openpolicyagent.org/downloads/latest/opa_linux_amd64 -O /usr/local/bin/opa
sudo chmod +x /usr/local/bin/opa

# 创建 OPA 服务
sudo tee /etc/systemd/system/opa.service > /dev/null <<EOF
[Unit]
Description=Open Policy Agent
After=network.target

[Service]
Type=simple
ExecStart=/usr/local/bin/opa run --server --addr=:8181 /opt/omnitrust/policy-manager/src/main/resources/opa
Restart=on-failure

[Install]
WantedBy=multi-user.target
EOF

sudo systemctl daemon-reload
sudo systemctl enable opa
sudo systemctl start opa
```

---

## 四、部署应用

### 1. 上传项目代码
```bash
# 方式A: 使用 Git
cd /opt
git clone <your-repo-url> omnitrust
cd omnitrust

# 方式B: 使用 SCP
# 在本地执行:
scp -r d:\table\c4_preject root@your-server-ip:/opt/omnitrust
```

### 2. 构建后端服务
```bash
cd /opt/omnitrust

# 构建所有服务
mvn clean install -DskipTests

# JAR 文件位置:
# api-gateway/target/api-gateway-*.jar
# policy-manager/target/policy-manager-*.jar
# data-collector/target/data-collector-*.jar
# blockchain-service/target/blockchain-service-*.jar
# alert-service/target/alert-service-*.jar
# attack-automation/target/attack-automation-*.jar
```

### 3. 构建前端
```bash
cd /opt/omnitrust/frontend

# 安装依赖
npm install

# 构建生产版本
npm run build

# 构建产物在 dist/ 目录
```

### 4. 配置后端服务
```bash
# 创建应用目录
sudo mkdir -p /opt/omnitrust/apps
sudo mkdir -p /opt/omnitrust/logs

# 复制 JAR 文件
sudo cp api-gateway/target/api-gateway-*.jar /opt/omnitrust/apps/api-gateway.jar
sudo cp policy-manager/target/policy-manager-*.jar /opt/omnitrust/apps/policy-manager.jar
sudo cp data-collector/target/data-collector-*.jar /opt/omnitrust/apps/data-collector.jar
sudo cp blockchain-service/target/blockchain-service-*.jar /opt/omnitrust/apps/blockchain-service.jar
sudo cp alert-service/target/alert-service-*.jar /opt/omnitrust/apps/alert-service.jar
sudo cp attack-automation/target/attack-automation-*.jar /opt/omnitrust/apps/attack-automation.jar
```

### 5. 创建 systemd 服务

#### API Gateway
```bash
sudo tee /etc/systemd/system/omnitrust-api-gateway.service > /dev/null <<EOF
[Unit]
Description=OmniTrust API Gateway
After=network.target mysql.service redis.service kafka.service

[Service]
Type=simple
User=root
WorkingDirectory=/opt/omnitrust
ExecStart=/usr/bin/java -Xms512m -Xmx1g -XX:+UseG1GC \\
  -Dspring.profiles.active=prod \\
  -Dserver.port=8080 \\
  -jar /opt/omnitrust/apps/api-gateway.jar
Restart=on-failure
RestartSec=10
StandardOutput=append:/opt/omnitrust/logs/api-gateway.log
StandardError=append:/opt/omnitrust/logs/api-gateway-error.log

[Install]
WantedBy=multi-user.target
EOF
```

#### Policy Manager
```bash
sudo tee /etc/systemd/system/omnitrust-policy-manager.service > /dev/null <<EOF
[Unit]
Description=OmniTrust Policy Manager
After=network.target mysql.service opa.service

[Service]
Type=simple
User=root
WorkingDirectory=/opt/omnitrust
ExecStart=/usr/bin/java -Xms512m -Xmx1g -XX:+UseG1GC \\
  -Dspring.profiles.active=prod \\
  -Dserver.port=8081 \\
  -Dspring.datasource.url="jdbc:mysql://localhost:3306/policy_db?useSSL=false&serverTimezone=Asia/Shanghai" \\
  -Dspring.datasource.username=omnitrust \\
  -Dspring.datasource.password=YourNewPassword123! \\
  -Dopa.url=http://localhost:8181 \\
  -jar /opt/omnitrust/apps/policy-manager.jar
Restart=on-failure
RestartSec=10
StandardOutput=append:/opt/omnitrust/logs/policy-manager.log
StandardError=append:/opt/omnitrust/logs/policy-manager-error.log

[Install]
WantedBy=multi-user.target
EOF
```

#### 其他服务类似创建...

### 6. 启动所有服务
```bash
sudo systemctl daemon-reload

# 启动所有服务
for service in api-gateway policy-manager data-collector blockchain-service alert-service attack-automation; do
  sudo systemctl enable omnitrust-${service}
  sudo systemctl start omnitrust-${service}
  echo "启动 ${service}..."
  sleep 5
done

# 查看状态
sudo systemctl status omnitrust-*
```

---

## 五、配置 Nginx

### 1. 安装 Nginx
```bash
sudo yum install -y nginx
sudo systemctl enable nginx
```

### 2. 部署前端静态文件
```bash
sudo cp -r /opt/omnitrust/frontend/dist/* /usr/share/nginx/html/
```

### 3. 配置 Nginx
```bash
sudo tee /etc/nginx/conf.d/omnitrust.conf > /dev/null <<'EOF'
upstream api_gateway {
    server localhost:8080;
}

server {
    listen 80;
    server_name _;

    # 前端静态文件
    location / {
        root /usr/share/nginx/html;
        index index.html;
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

    # 各微服务 (可选,用于直接访问)
    location /policy/ {
        proxy_pass http://localhost:8081/;
    }

    location /blockchain/ {
        proxy_pass http://localhost:8082/;
    }

    location /alert/ {
        proxy_pass http://localhost:8084/;
    }
}
EOF

# 测试配置
sudo nginx -t

# 重启 Nginx
sudo systemctl restart nginx
```

---

## 六、验证部署

### 1. 检查服务状态
```bash
# 检查所有服务
sudo systemctl status mysqld
sudo systemctl status redis
sudo systemctl status kafka
sudo systemctl status opa
sudo systemctl status nginx

# 检查应用服务
sudo systemctl status omnitrust-api-gateway
sudo systemctl status omnitrust-policy-manager
sudo systemctl status omnitrust-data-collector
sudo systemctl status omnitrust-blockchain-service
sudo systemctl status omnitrust-alert-service
sudo systemctl status omnitrust-attack-automation
```

### 2. 检查端口
```bash
netstat -tlnp | grep -E '80|3306|6379|9092|8181|8080|8081|8082|8083|8084|8085'
```

### 3. 查看日志
```bash
# 查看应用日志
tail -f /opt/omnitrust/logs/api-gateway.log
tail -f /opt/omnitrust/logs/policy-manager.log

# 查看 Nginx 日志
tail -f /var/log/nginx/access.log
tail -f /var/log/nginx/error.log
```

### 4. 测试访问
```bash
# 测试前端
curl -I http://localhost

# 测试 API
curl http://localhost:8080/actuator/health
curl http://localhost:8081/actuator/health
```

---

## 七、服务管理命令

### 启动服务
```bash
sudo systemctl start omnitrust-api-gateway
sudo systemctl start omnitrust-policy-manager
# ... 其他服务
```

### 停止服务
```bash
sudo systemctl stop omnitrust-api-gateway
sudo systemctl stop omnitrust-policy-manager
```

### 重启服务
```bash
sudo systemctl restart omnitrust-api-gateway
```

### 查看日志
```bash
tail -f /opt/omnitrust/logs/api-gateway.log
journalctl -u omnitrust-api-gateway -f
```

---

## 八、一键部署脚本

使用提供的 `deploy-traditional.sh` 脚本:

```bash
# 上传脚本到服务器
scp deploy-traditional.sh root@your-server-ip:/opt/

# 执行脚本
ssh root@your-server-ip
cd /opt
chmod +x deploy-traditional.sh
sudo ./deploy-traditional.sh
```

---

## 九、常见问题

### 1. 服务启动失败
```bash
# 查看详细错误
journalctl -u omnitrust-api-gateway -n 50

# 检查端口占用
netstat -tlnp | grep 8080
```

### 2. 数据库连接失败
```bash
# 测试数据库连接
mysql -uomnitrust -pYourNewPassword123! -e "SHOW DATABASES;"

# 检查 MySQL 日志
tail -f /var/log/mysqld.log
```

### 3. 前端无法访问后端
```bash
# 检查 Nginx 配置
sudo nginx -t

# 查看 Nginx 错误日志
tail -f /var/log/nginx/error.log
```

---

## 十、安全建议

1. **修改所有默认密码**
2. **配置防火墙**: 只开放 80, 443 端口
3. **启用 HTTPS**: 配置 SSL 证书
4. **定期备份**: 备份数据库和配置文件
5. **日志轮转**: 配置 logrotate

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
