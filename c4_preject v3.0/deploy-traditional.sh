#!/bin/bash
# OmniTrust 传统部署脚本 - 阿里云服务器 (不使用 Docker)
# 使用方法: sudo bash deploy-traditional.sh

set -e

echo "========================================"
echo "OmniTrust 传统部署脚本"
echo "========================================"

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

# 步骤1: 安装基础环境
echo ""
echo -e "${YELLOW}[步骤 1/8] 安装基础环境...${NC}"

# 更新系统
yum update -y

# 安装开发工具
yum groupinstall -y "Development Tools"
yum install -y wget curl git vim net-tools

# 安装 Java 17
echo "安装 Java 17..."
yum install -y java-17-openjdk java-17-openjdk-devel
java -version

# 安装 Maven
echo "安装 Maven..."
wget https://dlcdn.apache.org/maven/maven-3/3.9.6/binaries/apache-maven-3.9.6-bin.tar.gz -P /opt
tar -xzf /opt/apache-maven-3.9.6-bin.tar.gz -C /opt
ln -sf /opt/apache-maven-3.9.6 /opt/maven
echo 'export MAVEN_HOME=/opt/maven' >> /etc/profile
echo 'export PATH=$MAVEN_HOME/bin:$PATH' >> /etc/profile
source /etc/profile
mvn -version

# 安装 Node.js 18
echo "安装 Node.js 18..."
curl -fsSL https://rpm.nodesource.com/setup_18.x | bash -
yum install -y nodejs
node -v
npm -v

# 安装 Nginx
echo "安装 Nginx..."
yum install -y epel-release
yum install -y nginx
systemctl enable nginx
systemctl start nginx

echo -e "${GREEN}基础环境安装完成${NC}"

# 步骤2: 安装 MySQL 8.0
echo ""
echo -e "${YELLOW}[步骤 2/8] 安装 MySQL 8.0...${NC}"

# 添加 MySQL 官方源
rpm -Uvh https://dev.mysql.com/get/mysql80-community-release-el7-3.noarch.rpm

# 安装 MySQL
yum install -y mysql-community-server

# 启动 MySQL
systemctl enable mysqld
systemctl start mysqld

# 获取临时密码
TEMP_PASSWORD=$(grep 'temporary password' /var/log/mysqld.log | awk '{print $NF}')
echo "MySQL 临时密码: ${TEMP_PASSWORD}"

# 设置新密码
NEW_PASSWORD="OmniTrust@$(date +%s)"
echo "MySQL 新密码: ${NEW_PASSWORD}"

# 修改 root 密码
mysql --connect-expired-password -uroot -p"${TEMP_PASSWORD}" <<EOF
ALTER USER 'root'@'localhost' IDENTIFIED BY '${NEW_PASSWORD}';
FLUSH PRIVILEGES;
EOF

# 创建数据库
mysql -uroot -p"${NEW_PASSWORD}" <<EOF
CREATE DATABASE IF NOT EXISTS policy_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'omnitrust'@'localhost' IDENTIFIED BY '${NEW_PASSWORD}';
GRANT ALL PRIVILEGES ON policy_db.* TO 'omnitrust'@'localhost';
FLUSH PRIVILEGES;
EOF

echo -e "${GREEN}MySQL 安装完成${NC}"

# 步骤3: 安装 Redis
echo ""
echo -e "${YELLOW}[步骤 3/8] 安装 Redis...${NC}"

yum install -y redis
systemctl enable redis
systemctl start redis

# 配置 Redis
sed -i 's/^# requirepass.*/requirepass OmniTrustRedis2024/' /etc/redis.conf
sed -i 's/^maxmemory.*/maxmemory 512mb/' /etc/redis.conf
systemctl restart redis

echo -e "${GREEN}Redis 安装完成${NC}"

# 步骤4: 安装 Kafka
echo ""
echo -e "${YELLOW}[步骤 4/8] 安装 Kafka...${NC}"

# 安装 Java (Kafka 依赖)
# 已在步骤1安装

# 下载 Kafka
wget https://archive.apache.org/dist/kafka/3.6.1/kafka_2.13-3.6.1.tgz -P /opt
tar -xzf /opt/kafka_2.13-3.6.1.tgz -C /opt
ln -sf /opt/kafka_2.13-3.6.1 /opt/kafka

# 创建 systemd 服务
cat > /etc/systemd/system/zookeeper.service <<EOF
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

cat > /etc/systemd/system/kafka.service <<EOF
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
systemctl daemon-reload
systemctl enable zookeeper
systemctl start zookeeper
sleep 5
systemctl enable kafka
systemctl start kafka

echo -e "${GREEN}Kafka 安装完成${NC}"

# 步骤5: 安装 OPA
echo ""
echo -e "${YELLOW}[步骤 5/8] 安装 OPA (Open Policy Agent)...${NC}"

wget https://openpolicyagent.org/downloads/latest/opa_linux_amd64 -O /usr/local/bin/opa
chmod +x /usr/local/bin/opa

# 创建 OPA 服务
cat > /etc/systemd/system/opa.service <<EOF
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

systemctl daemon-reload
systemctl enable opa
systemctl start opa

echo -e "${GREEN}OPA 安装完成${NC}"

# 步骤6: 构建项目
echo ""
echo -e "${YELLOW}[步骤 6/8] 构建项目...${NC}"

# 假设项目代码在 /opt/omnitrust
cd /opt/omnitrust

# 构建后端服务
echo "构建后端服务..."
mvn clean install -DskipTests

# 构建前端
echo "构建前端..."
cd frontend
npm install
npm run build
cd ..

echo -e "${GREEN}项目构建完成${NC}"

# 步骤7: 配置并启动后端服务
echo ""
echo -e "${YELLOW}[步骤 7/8] 配置并启动后端服务...${NC}"

# 创建应用目录
mkdir -p /opt/omnitrust/apps
mkdir -p /opt/omnitrust/logs

# 复制 JAR 文件
cp api-gateway/target/api-gateway-*.jar /opt/omnitrust/apps/api-gateway.jar
cp policy-manager/target/policy-manager-*.jar /opt/omnitrust/apps/policy-manager.jar
cp data-collector/target/data-collector-*.jar /opt/omnitrust/apps/data-collector.jar
cp blockchain-service/target/blockchain-service-*.jar /opt/omnitrust/apps/blockchain-service.jar
cp alert-service/target/alert-service-*.jar /opt/omnitrust/apps/alert-service.jar
cp attack-automation/target/attack-automation-*.jar /opt/omnitrust/apps/attack-automation.jar

# 创建 systemd 服务文件
for service in api-gateway policy-manager data-collector blockchain-service alert-service attack-automation; do
  port=8080
  case $service in
    api-gateway) port=8080 ;;
    policy-manager) port=8081 ;;
    data-collector) port=8085 ;;
    blockchain-service) port=8082 ;;
    alert-service) port=8084 ;;
    attack-automation) port=8083 ;;
  esac

  cat > /etc/systemd/system/omnitrust-${service}.service <<EOF
[Unit]
Description=OmniTrust ${service}
After=network.target mysql.service redis.service kafka.service

[Service]
Type=simple
User=root
WorkingDirectory=/opt/omnitrust
ExecStart=/usr/bin/java -Xms512m -Xmx1g -XX:+UseG1GC -jar /opt/omnitrust/apps/${service}.jar --server.port=${port}
Restart=on-failure
RestartSec=10
StandardOutput=append:/opt/omnitrust/logs/${service}.log
StandardError=append:/opt/omnitrust/logs/${service}-error.log

[Install]
WantedBy=multi-user.target
EOF
done

# 启动所有服务
systemctl daemon-reload
for service in api-gateway policy-manager data-collector blockchain-service alert-service attack-automation; do
  systemctl enable omnitrust-${service}
  systemctl start omnitrust-${service}
  echo "启动 ${service}..."
  sleep 5
done

echo -e "${GREEN}后端服务启动完成${NC}"

# 步骤8: 配置 Nginx
echo ""
echo -e "${YELLOW}[步骤 8/8] 配置 Nginx...${NC}"

# 复制前端构建文件
cp -r frontend/dist/* /usr/share/nginx/html/

# 配置 Nginx
cat > /etc/nginx/conf.d/omnitrust.conf <<EOF
upstream api_gateway {
    server localhost:8080;
}

server {
    listen 80;
    server_name _;

    # 前端
    location / {
        root /usr/share/nginx/html;
        index index.html;
        try_files \$uri \$uri/ /index.html;
    }

    # API 网关
    location /api/ {
        proxy_pass http://api_gateway/;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
    }

    # WebSocket
    location /ws/ {
        proxy_pass http://api_gateway/ws/;
        proxy_http_version 1.1;
        proxy_set_header Upgrade \$http_upgrade;
        proxy_set_header Connection "upgrade";
        proxy_set_header Host \$host;
    }
}
EOF

# 重启 Nginx
nginx -t
systemctl restart nginx

echo -e "${GREEN}Nginx 配置完成${NC}"

# 完成
echo ""
echo "========================================"
echo -e "${GREEN}部署完成!${NC}"
echo "========================================"
echo ""
echo "访问地址: http://$(curl -s ifconfig.me)"
echo ""
echo "服务状态:"
echo "  MySQL: systemctl status mysqld"
echo "  Redis: systemctl status redis"
echo "  Kafka: systemctl status kafka"
echo "  OPA: systemctl status opa"
echo "  后端服务: systemctl status omnitrust-*"
echo "  Nginx: systemctl status nginx"
echo ""
echo "日志位置: /opt/omnitrust/logs/"
echo ""
echo "数据库信息:"
echo "  数据库: policy_db"
echo "  用户: omnitrust"
echo "  密码: ${NEW_PASSWORD}"
