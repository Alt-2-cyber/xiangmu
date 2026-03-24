#!/bin/bash
# OmniTrust 完整部署脚本 - 阿里云服务器
# 使用方法: sudo bash deploy-commands.sh

set -e

echo "========================================"
echo "OmniTrust 部署脚本"
echo "========================================"

# 步骤1: 配置 Docker 镜像源
echo ""
echo "[步骤 1/5] 配置 Docker 镜像源..."
systemctl stop docker
mkdir -p /etc/docker

tee /etc/docker/daemon.json <<-'EOF'
{
  "registry-mirrors": [
    "https://registry.cn-hangzhou.aliyuncs.com",
    "https://mirror.ccs.tencentyun.com",
    "https://docker.mirrors.ustc.edu.cn",
    "https://hub-mirror.c.163.com"
  ],
  "max-concurrent-downloads": 10,
  "log-driver": "json-file",
  "log-opts": {
    "max-size": "100m",
    "max-file": "3"
  }
}
EOF

systemctl daemon-reload
systemctl start docker
systemctl enable docker

echo "Docker 镜像源配置完成"
docker info | grep -A 5 "Registry Mirrors"

# 步骤2: 拉取基础镜像
echo ""
echo "[步骤 2/5] 拉取基础镜像..."
docker pull mysql:8.0
docker pull redis:7-alpine
docker pull confluentinc/cp-kafka:7.4.0
docker pull confluentinc/cp-zookeeper:7.4.0
docker pull openpolicyagent/opa:latest
docker pull eclipse-temurin:17-jre-alpine
docker pull node:18-alpine
docker pull nginx:alpine

echo "基础镜像拉取完成"

# 步骤3: 配置环境变量
echo ""
echo "[步骤 3/5] 配置环境变量..."

# 生成随机密钥
JWT_SECRET=$(openssl rand -base64 32)
DB_PASSWORD="OmniTrust@$(date +%s)"
REDIS_PASSWORD="Redis@$(date +%s)"

# 创建环境变量文件
cat > .env.prod <<EOF
# JWT密钥
JWT_SECRET=${JWT_SECRET}

# 数据库配置
DB_HOST=mysql
DB_PORT=3306
DB_NAME=policy_db
DB_USERNAME=omnitrust
DB_PASSWORD=${DB_PASSWORD}

# Redis配置
REDIS_HOST=redis
REDIS_PORT=6379
REDIS_PASSWORD=${REDIS_PASSWORD}

# Kafka配置
KAFKA_BROKERS=kafka:9092

# OPA配置
OPA_URL=http://opa:8181
EOF

echo "环境变量配置完成 (保存在 .env.prod)"
echo "数据库密码: ${DB_PASSWORD}"
echo "Redis密码: ${REDIS_PASSWORD}"

# 步骤4: 构建项目镜像
echo ""
echo "[步骤 4/5] 构建项目镜像..."

# 构建前端
echo "构建前端..."
cd frontend
docker build -t omnitrust-frontend:latest .
cd ..

# 构建后端服务
echo "构建 API Gateway..."
cd api-gateway
docker build -t omnitrust-api-gateway:latest .
cd ..

echo "构建 Policy Manager..."
cd policy-manager
docker build -t omnitrust-policy-manager:latest .
cd ..

echo "构建 Data Collector..."
cd data-collector
docker build -t omnitrust-data-collector:latest .
cd ..

echo "构建 Blockchain Service..."
cd blockchain-service
docker build -t omnitrust-blockchain-service:latest .
cd ..

echo "构建 Alert Service..."
cd alert-service
docker build -t omnitrust-alert-service:latest .
cd ..

echo "构建 Attack Automation..."
cd attack-automation
docker build -t omnitrust-attack-automation:latest .
cd ..

echo "项目镜像构建完成"

# 步骤5: 启动服务
echo ""
echo "[步骤 5/5] 启动服务..."
docker-compose -f docker-compose.prod.yml --env-file .env.prod up -d

# 等待服务启动
echo "等待服务启动..."
sleep 30

# 检查服务状态
echo ""
echo "========================================"
echo "服务状态:"
echo "========================================"
docker-compose -f docker-compose.prod.yml ps

echo ""
echo "========================================"
echo "部署完成!"
echo "========================================"
echo ""
echo "访问地址:"
echo "  前端: http://$(curl -s ifconfig.me)"
echo "  API网关: http://$(curl -s ifconfig.me):8080"
echo ""
echo "查看日志:"
echo "  docker-compose -f docker-compose.prod.yml logs -f"
echo ""
echo "停止服务:"
echo "  docker-compose -f docker-compose.prod.yml down"
