# OmniTrust 阿里云部署指南

## 📋 服务器要求

### 最低配置
- CPU: 2 核
- 内存: 4 GB
- 硬盘: 40 GB
- 带宽: 3 Mbps

### 推荐配置
- CPU: 4 核
- 内存: 8 GB
- 硬盘: 100 GB
- 带宽: 5 Mbps

### 操作系统
- CentOS 7.9 / 8.x
- Ubuntu 20.04 / 22.04
- Alibaba Cloud Linux 3

## 🚀 部署方式

### 方式 1：Docker Compose（推荐）

#### 1. 连接服务器

```bash
ssh root@your-server-ip
```

#### 2. 安装 Docker

**CentOS:**
```bash
# 安装 Docker
yum install -y yum-utils
yum-config-manager --add-repo https://mirrors.aliyun.com/docker-ce/linux/centos/docker-ce.repo
yum install -y docker-ce docker-ce-cli containerd.io

# 启动 Docker
systemctl start docker
systemctl enable docker

# 配置 Docker 镜像加速（阿里云）
mkdir -p /etc/docker
tee /etc/docker/daemon.json <<-'EOF'
{
  "registry-mirrors": ["https://your-mirror-id.mirror.aliyuncs.com"]
}
EOF
systemctl restart docker
```

**Ubuntu:**
```bash
# 安装 Docker
apt update
apt install -y apt-transport-https ca-certificates curl gnupg lsb-release
curl -fsSL https://mirrors.aliyun.com/docker-ce/linux/ubuntu/gpg | gpg --dearmor -o /usr/share/keyrings/docker-archive-keyring.gpg
echo "deb [arch=amd64 signed-by=/usr/share/keyrings/docker-archive-keyring.gpg] https://mirrors.aliyun.com/docker-ce/linux/ubuntu $(lsb_release -cs) stable" | tee /etc/apt/sources.list.d/docker.list > /dev/null
apt update
apt install -y docker-ce docker-ce-cli containerd.io

# 启动 Docker
systemctl start docker
systemctl enable docker
```

#### 3. 安装 Docker Compose

```bash
# 下载 Docker Compose
curl -L "https://github.com/docker/compose/releases/download/v2.24.0/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose

# 添加执行权限
chmod +x /usr/local/bin/docker-compose

# 验证安装
docker-compose --version
```

#### 4. 上传项目文件

**方式 A：使用 Git**
```bash
# 安装 Git
yum install -y git  # CentOS
# apt install -y git  # Ubuntu

# 克隆项目
git clone https://github.com/your-repo/omnitrust.git
cd omnitrust
```

**方式 B：使用 SCP 上传**
```bash
# 在本地执行
scp -r d:/table/c4_preject root@your-server-ip:/opt/omnitrust

# 在服务器上
cd /opt/omnitrust
```

#### 5. 配置环境变量

```bash
# 创建环境变量文件
cat > .env << EOF
# JWT Secret（生产环境必须修改）
JWT_SECRET=$(openssl rand -base64 32)

# 数据库密码
DB_PASSWORD=your-strong-password

# 域名配置
DOMAIN=your-domain.com

# 阿里云镜像加速
DOCKER_MIRROR=https://your-mirror-id.mirror.aliyuncs.com
EOF

# 查看生成的 JWT Secret
cat .env
```

#### 6. 启动服务

```bash
# 构建并启动所有服务
docker-compose up -d

# 查看服务状态
docker-compose ps

# 查看日志
docker-compose logs -f
```

#### 7. 配置防火墙

**阿里云安全组：**
- 开放端口：80 (HTTP)、443 (HTTPS)、8080 (API Gateway)

**服务器防火墙：**
```bash
# CentOS
firewall-cmd --permanent --add-port=80/tcp
firewall-cmd --permanent --add-port=443/tcp
firewall-cmd --permanent --add-port=8080/tcp
firewall-cmd --reload

# Ubuntu
ufw allow 80/tcp
ufw allow 443/tcp
ufw allow 8080/tcp
ufw reload
```

### 方式 2：Kubernetes（生产环境）

#### 1. 创建 Kubernetes 配置

```bash
# 创建命名空间
kubectl create namespace omnitrust

# 部署服务
kubectl apply -f k8s/ -n omnitrust
```

#### 2. 配置 Ingress

```yaml
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: omnitrust-ingress
  namespace: omnitrust
spec:
  rules:
  - host: your-domain.com
    http:
      paths:
      - path: /
        pathType: Prefix
        backend:
          service:
            name: frontend
            port:
              number: 80
      - path: /api
        pathType: Prefix
        backend:
          service:
            name: api-gateway
            port:
              number: 8080
```

## 🔧 配置优化

### 1. MySQL 配置

```bash
# 创建 MySQL 配置
cat > mysql.cnf << EOF
[mysqld]
max_connections=500
innodb_buffer_pool_size=1G
innodb_log_file_size=256M
query_cache_size=64M
EOF

# 重启 MySQL
docker-compose restart mysql
```

### 2. JVM 配置

```yaml
# docker-compose.yml
services:
  policy-manager:
    environment:
      - JAVA_OPTS=-Xms512m -Xmx1g -XX:+UseG1GC
```

### 3. Nginx 配置

```nginx
# 启用 Gzip 压缩
gzip on;
gzip_types text/plain text/css application/json application/javascript text/xml application/xml;

# 启用缓存
location ~* \.(jpg|jpeg|png|gif|ico|css|js)$ {
    expires 7d;
    add_header Cache-Control "public, immutable";
}
```

## 🔐 安全配置

### 1. 配置 HTTPS（Let's Encrypt）

```bash
# 安装 Certbot
yum install -y certbot  # CentOS
# apt install -y certbot  # Ubuntu

# 获取证书
certbot certonly --standalone -d your-domain.com

# 配置 Nginx
cat > /etc/nginx/conf.d/ssl.conf << EOF
server {
    listen 443 ssl;
    server_name your-domain.com;

    ssl_certificate /etc/letsencrypt/live/your-domain.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/your-domain.com/privkey.pem;

    location / {
        proxy_pass http://localhost:80;
    }
}

server {
    listen 80;
    server_name your-domain.com;
    return 301 https://$server_name$request_uri;
}
EOF

# 重启 Nginx
nginx -s reload
```

### 2. 修改默认密码

```bash
# 修改数据库密码
docker exec -it omnitrust-mysql mysql -u root -p
ALTER USER 'root'@'localhost' IDENTIFIED BY 'new-password';
FLUSH PRIVILEGES;
```

### 3. 配置 JWT Secret

```bash
# 生成强密钥
openssl rand -base64 32

# 更新环境变量
export JWT_SECRET="your-generated-secret"
```

## 📊 监控配置

### 1. 安装监控工具

```bash
# 安装 Prometheus
docker run -d --name prometheus \
  -p 9090:9090 \
  prom/prometheus

# 安装 Grafana
docker run -d --name grafana \
  -p 3001:3000 \
  grafana/grafana
```

### 2. 配置日志收集

```bash
# 安装 ELK Stack
docker-compose -f docker-compose.logging.yml up -d
```

## 🔄 备份策略

### 1. 数据库备份

```bash
# 创建备份脚本
cat > /opt/backup.sh << 'EOF'
#!/bin/bash
DATE=$(date +%Y%m%d_%H%M%S)
BACKUP_DIR="/opt/backups"
mkdir -p $BACKUP_DIR

# 备份 MySQL
docker exec omnitrust-mysql mysqldump -u root -p$DB_PASSWORD --all-databases > $BACKUP_DIR/mysql_$DATE.sql

# 删除 7 天前的备份
find $BACKUP_DIR -name "*.sql" -mtime +7 -delete
EOF

chmod +x /opt/backup.sh

# 添加定时任务
crontab -e
# 每天凌晨 2 点备份
0 2 * * * /opt/backup.sh
```

### 2. 上传到 OSS

```bash
# 安装 ossutil
wget http://gosspublic.alicdn.com/ossutil/1.7.14/ossutil64
chmod 755 ossutil64

# 配置
./ossutil64 config -e oss-cn-hangzhou.aliyuncs.com -i your-access-key -k your-secret-key

# 上传备份
./ossutil64 cp /opt/backups/mysql_$(date +%Y%m%d).sql oss://your-bucket/backups/
```

## 🐛 故障排查

### 1. 查看服务状态

```bash
# 查看所有容器
docker-compose ps

# 查看容器日志
docker-compose logs -f api-gateway

# 查看容器资源使用
docker stats
```

### 2. 重启服务

```bash
# 重启单个服务
docker-compose restart api-gateway

# 重启所有服务
docker-compose restart

# 重新构建并启动
docker-compose up -d --build
```

### 3. 清理资源

```bash
# 清理未使用的镜像
docker image prune -a

# 清理未使用的容器
docker container prune

# 清理所有未使用资源
docker system prune -a
```

## 📝 维护操作

### 更新应用

```bash
# 拉取最新代码
git pull

# 重新构建并启动
docker-compose up -d --build

# 查看日志
docker-compose logs -f
```

### 扩容服务

```bash
# 扩容 API Gateway
docker-compose up -d --scale api-gateway=3
```

### 迁移数据

```bash
# 导出数据
docker exec omnitrust-mysql mysqldump -u root -p policy_db > policy_db.sql

# 导入数据
docker exec -i omnitrust-mysql mysql -u root -p policy_db < policy_db.sql
```

## 📋 检查清单

### 部署前
- [ ] 服务器配置满足要求
- [ ] Docker 和 Docker Compose 已安装
- [ ] 防火墙端口已开放
- [ ] 域名已解析到服务器 IP
- [ ] SSL 证书已配置

### 部署后
- [ ] 所有服务正常运行
- [ ] 前端可以访问
- [ ] API 可以正常调用
- [ ] 数据库连接正常
- [ ] 日志正常输出
- [ ] 监控正常工作

### 安全检查
- [ ] 默认密码已修改
- [ ] JWT Secret 已更新
- [ ] HTTPS 已启用
- [ ] 防火墙已配置
- [ ] 定期备份已设置

## 📞 技术支持

- 部署问题: https://github.com/omnitrust/security-platform/issues
- 阿里云工单: https://workorder.console.aliyun.com/
