# OmniTrust 安全平台 - 阿里云完整部署指南

## 问题诊断

您遇到的错误:
```
Error response from daemon: Get "https://registry-1.docker.io/v2/": net/http: request canceled while waiting for connection
```

**原因**: Docker 无法连接到 Docker Hub,需要配置国内镜像源。

---

## 完整部署步骤

### 第一步: 配置 Docker 镜像源 (必须执行)

```bash
# 1. 停止 Docker 服务
sudo systemctl stop docker

# 2. 创建配置目录
sudo mkdir -p /etc/docker

# 3. 写入镜像源配置
sudo tee /etc/docker/daemon.json <<-'EOF'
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

# 4. 重启 Docker
sudo systemctl daemon-reload
sudo systemctl start docker

# 5. 验证配置
docker info | grep -A 5 "Registry Mirrors"
```

**预期输出**:
```
Registry Mirrors:
  https://registry.cn-hangzhou.aliyuncs.com/
  https://mirror.ccs.tencentyun.com/
  https://docker.mirrors.ustc.edu.cn/
  https://hub-mirror.c.163.com/
```

---

### 第二步: 拉取基础镜像

```bash
# 拉取所有需要的基础镜像
echo "开始拉取镜像..."

docker pull mysql:8.0
docker pull redis:7-alpine
docker pull confluentinc/cp-zookeeper:7.4.0
docker pull confluentinc/cp-kafka:7.4.0
docker pull openpolicyagent/opa:latest
docker pull eclipse-temurin:17-jre-alpine
docker pull node:18-alpine
docker pull nginx:alpine

echo "镜像拉取完成"
docker images
```

---

### 第三步: 配置环境变量

```bash
cd /opt/omnitrust/c4_preject

# 生成随机密码
JWT_SECRET=$(openssl rand -base64 32)
DB_PASSWORD="OmniTrust@$(date +%s)"

# 创建环境变量文件
cat > .env.prod <<EOF
# JWT密钥
JWT_SECRET=${JWT_SECRET}

# 数据库密码
DB_PASSWORD=${DB_PASSWORD}
EOF

echo "环境变量已配置:"
echo "JWT_SECRET: ${JWT_SECRET}"
echo "DB_PASSWORD: ${DB_PASSWORD}"
```

---

### 第四步: 构建项目镜像

```bash
cd /opt/omnitrust/c4_preject

# 构建前端
echo "构建前端镜像..."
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

echo "所有镜像构建完成"
docker images | grep omnitrust
```

---

### 第五步: 启动服务

```bash
cd /opt/omnitrust/c4_preject

# 停止旧容器(如果存在)
docker-compose -f docker-compose.prod.yml down

# 启动所有服务
docker-compose -f docker-compose.prod.yml up -d

# 查看启动日志
docker-compose -f docker-compose.prod.yml logs -f
```

---

### 第六步: 验证部署

```bash
# 1. 查看容器状态
docker-compose -f docker-compose.prod.yml ps

# 2. 检查服务健康状态
docker inspect omnitrust-mysql | grep -A 5 "Health"
docker inspect omnitrust-redis | grep -A 5 "Health"

# 3. 检查端口监听
netstat -tlnp | grep -E '80|3306|6379|9092|8181|8080|8081|8082|8083|8084'

# 4. 测试服务连接
curl -I http://localhost:80
curl http://localhost:8080/actuator/health
curl http://localhost:8081/actuator/health
```

---

## 服务端口说明

| 服务 | 端口 | 说明 |
|------|------|------|
| Frontend | 80 | 前端控制台 |
| API Gateway | 8080 | API网关入口 |
| Policy Manager | 8081 | 策略管理服务 |
| Blockchain Service | 8082 | 区块链存证服务 |
| Attack Automation | 8083 | 攻防演练服务 |
| Alert Service | 8084 | 告警服务 |
| MySQL | 3306 | 数据库 |
| Redis | 6379 | 缓存 |
| Kafka | 9092 | 消息队列 |
| OPA | 8181 | 策略引擎 |

---

## 常见问题排查

### 问题1: 镜像拉取仍然超时

**解决方案**:
```bash
# 测试镜像源连接
curl -I https://registry.cn-hangzhou.aliyuncs.com/v2/

# 如果无法连接,使用备用镜像源
sudo tee /etc/docker/daemon.json <<-'EOF'
{
  "registry-mirrors": [
    "https://docker.m.daocloud.io",
    "https://dockerproxy.com",
    "https://docker.mirrors.ustc.edu.cn",
    "https://docker.nju.edu.cn"
  ]
}
EOF

sudo systemctl restart docker
```

### 问题2: MySQL 启动失败

**解决方案**:
```bash
# 查看MySQL日志
docker logs omnitrust-mysql

# 常见原因: 数据卷权限问题
sudo chown -R 999:999 /var/lib/docker/volumes/c4_preject_mysql-data/_data

# 重启MySQL
docker restart omnitrust-mysql
```

### 问题3: 服务健康检查失败

**解决方案**:
```bash
# 查看服务日志
docker logs omnitrust-api-gateway
docker logs omnitrust-policy-manager

# 检查依赖服务
docker exec -it omnitrust-mysql mysql -uroot -p${DB_PASSWORD} -e "SHOW DATABASES;"
docker exec -it omnitrust-redis redis-cli ping
```

### 问题4: 前端无法访问后端

**解决方案**:
```bash
# 检查网络连接
docker network inspect c4_preject_omnitrust-network

# 检查API Gateway日志
docker logs omnitrust-api-gateway | grep -i error

# 测试服务间连接
docker exec -it omnitrust-frontend ping api-gateway
```

---

## 一键部署脚本

将以下脚本保存为 `deploy.sh` 并执行:

```bash
#!/bin/bash
set -e

echo "========================================"
echo "OmniTrust 一键部署脚本"
echo "========================================"

# 1. 配置Docker镜像源
echo "[1/6] 配置Docker镜像源..."
sudo systemctl stop docker
sudo mkdir -p /etc/docker
sudo tee /etc/docker/daemon.json <<-'EOF'
{
  "registry-mirrors": [
    "https://registry.cn-hangzhou.aliyuncs.com",
    "https://mirror.ccs.tencentyun.com",
    "https://docker.mirrors.ustc.edu.cn"
  ]
}
EOF
sudo systemctl daemon-reload
sudo systemctl start docker

# 2. 拉取基础镜像
echo "[2/6] 拉取基础镜像..."
docker pull mysql:8.0
docker pull redis:7-alpine
docker pull confluentinc/cp-zookeeper:7.4.0
docker pull confluentinc/cp-kafka:7.4.0
docker pull openpolicyagent/opa:latest

# 3. 配置环境变量
echo "[3/6] 配置环境变量..."
JWT_SECRET=$(openssl rand -base64 32)
DB_PASSWORD="OmniTrust@$(date +%s)"
cat > .env.prod <<EOF
JWT_SECRET=${JWT_SECRET}
DB_PASSWORD=${DB_PASSWORD}
EOF

# 4. 构建项目镜像
echo "[4/6] 构建项目镜像..."
for service in frontend api-gateway policy-manager data-collector blockchain-service alert-service attack-automation; do
  echo "构建 ${service}..."
  cd ${service}
  docker build -t omnitrust-${service}:latest .
  cd ..
done

# 5. 启动服务
echo "[5/6] 启动服务..."
docker-compose -f docker-compose.prod.yml down
docker-compose -f docker-compose.prod.yml up -d

# 6. 验证部署
echo "[6/6] 验证部署..."
sleep 30
docker-compose -f docker-compose.prod.yml ps

echo "========================================"
echo "部署完成!"
echo "访问地址: http://$(curl -s ifconfig.me)"
echo "========================================"
```

---

## 维护命令

```bash
# 查看所有服务状态
docker-compose -f docker-compose.prod.yml ps

# 查看服务日志
docker-compose -f docker-compose.prod.yml logs -f [service-name]

# 重启单个服务
docker-compose -f docker-compose.prod.yml restart [service-name]

# 停止所有服务
docker-compose -f docker-compose.prod.yml down

# 更新单个服务
docker-compose -f docker-compose.prod.yml up -d --build [service-name]

# 查看资源使用
docker stats

# 清理未使用的镜像
docker image prune -a
```

---

## 安全建议

1. **修改默认密码**: 生产环境必须修改数据库密码和JWT密钥
2. **配置防火墙**: 只开放必要端口 (80, 443)
3. **启用HTTPS**: 配置SSL证书
4. **定期备份**: 备份MySQL数据和配置文件
5. **监控告警**: 配置服务监控和告警

---

## 下一步

部署完成后,请执行以下操作:

1. 访问 `http://your-server-ip` 查看前端控制台
2. 使用默认账号登录 (需要查看项目文档)
3. 配置安全策略和规则
4. 设置定期备份任务

如有问题,请查看服务日志或联系技术支持。
