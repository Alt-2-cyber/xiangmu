# 阿里云快速部署指南

## 🚀 一键部署（推荐）

### 步骤 1：上传项目到服务器

**方式 A：使用 SCP**
```bash
# 在本地执行
scp -r d:/table/c4_preject root@your-server-ip:/opt/omnitrust
```

**方式 B：使用 Git**
```bash
# 在服务器执行
ssh root@your-server-ip
git clone https://github.com/your-repo/omnitrust.git /opt/omnitrust
cd /opt/omnitrust
```

### 步骤 2：运行部署脚本

```bash
# 连接服务器
ssh root@your-server-ip

# 进入项目目录
cd /opt/omnitrust

# 添加执行权限
chmod +x deploy-aliyun.sh

# 运行部署脚本
./deploy-aliyun.sh
```

### 步骤 3：配置阿里云安全组

在阿里云控制台配置安全组规则：

| 端口范围 | 授权对象 | 说明 |
|---------|---------|------|
| 80/80 | 0.0.0.0/0 | HTTP |
| 443/443 | 0.0.0.0/0 | HTTPS |
| 8080/8080 | 0.0.0.0/0 | API Gateway |

### 步骤 4：访问应用

- 前端: http://your-server-ip
- API: http://your-server-ip:8080
- 默认账号: admin / admin123

## 📋 手动部署步骤

### 1. 安装 Docker

```bash
# CentOS
yum install -y yum-utils
yum-config-manager --add-repo https://mirrors.aliyun.com/docker-ce/linux/centos/docker-ce.repo
yum install -y docker-ce docker-ce-cli containerd.io
systemctl start docker
systemctl enable docker

# Ubuntu
apt update && apt install -y docker.io
systemctl start docker
systemctl enable docker
```

### 2. 安装 Docker Compose

```bash
curl -L "https://github.com/docker/compose/releases/download/v2.24.0/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
chmod +x /usr/local/bin/docker-compose
```

### 3. 配置镜像加速

```bash
mkdir -p /etc/docker
tee /etc/docker/daemon.json <<-'EOF'
{
  "registry-mirrors": ["https://your-mirror-id.mirror.aliyuncs.com"]
}
EOF
systemctl restart docker
```

### 4. 部署应用

```bash
cd /opt/omnitrust

# 生成环境变量
export JWT_SECRET=$(openssl rand -base64 32)
export DB_PASSWORD=$(openssl rand -base64 16)

# 启动服务
docker-compose -f docker-compose.prod.yml up -d
```

### 5. 查看状态

```bash
# 查看服务状态
docker-compose -f docker-compose.prod.yml ps

# 查看日志
docker-compose -f docker-compose.prod.yml logs -f
```

## 🔧 常用命令

### 服务管理

```bash
# 启动服务
docker-compose -f docker-compose.prod.yml up -d

# 停止服务
docker-compose -f docker-compose.prod.yml down

# 重启服务
docker-compose -f docker-compose.prod.yml restart

# 查看日志
docker-compose -f docker-compose.prod.yml logs -f [service-name]

# 查看状态
docker-compose -f docker-compose.prod.yml ps
```

### 更新应用

```bash
# 拉取最新代码
git pull

# 重新构建并启动
docker-compose -f docker-compose.prod.yml up -d --build
```

### 备份数据

```bash
# 备份 MySQL
docker exec omnitrust-mysql mysqldump -u root -p policy_db > backup_$(date +%Y%m%d).sql

# 备份到 OSS
# 安装 ossutil 后
ossutil cp backup_$(date +%Y%m%d).sql oss://your-bucket/backups/
```

## 🐛 故障排查

### 查看日志

```bash
# 查看所有日志
docker-compose -f docker-compose.prod.yml logs

# 查看特定服务日志
docker-compose -f docker-compose.prod.yml logs api-gateway

# 实时查看日志
docker-compose -f docker-compose.prod.yml logs -f
```

### 重启服务

```bash
# 重启单个服务
docker-compose -f docker-compose.prod.yml restart api-gateway

# 重启所有服务
docker-compose -f docker-compose.prod.yml restart
```

### 清理资源

```bash
# 清理未使用的镜像
docker image prune -a

# 清理所有未使用资源
docker system prune -a
```

## 📊 性能优化

### JVM 调优

编辑 `docker-compose.prod.yml`：

```yaml
services:
  api-gateway:
    environment:
      - JAVA_OPTS=-Xms1g -Xmx2g -XX:+UseG1GC -XX:MaxGCPauseMillis=200
```

### MySQL 调优

编辑 `mysql.cnf`：

```ini
[mysqld]
innodb_buffer_pool_size=2G
max_connections=1000
```

### Redis 调优

```yaml
services:
  redis:
    command:
      - redis-server
      - --maxmemory 1gb
      - --maxmemory-policy allkeys-lru
```

## 🔐 安全加固

### 1. 修改默认密码

```bash
# 进入 MySQL 容器
docker exec -it omnitrust-mysql mysql -u root -p

# 修改密码
ALTER USER 'root'@'localhost' IDENTIFIED BY 'new-strong-password';
FLUSH PRIVILEGES;
```

### 2. 配置 HTTPS

```bash
# 安装 Certbot
yum install -y certbot  # CentOS
# apt install -y certbot  # Ubuntu

# 获取证书
certbot certonly --standalone -d your-domain.com

# 配置 Nginx (需要修改前端 nginx.conf)
```

### 3. 配置防火墙

```bash
# CentOS
firewall-cmd --permanent --add-port=80/tcp
firewall-cmd --permanent --add-port=443/tcp
firewall-cmd --reload

# Ubuntu
ufw allow 80/tcp
ufw allow 443/tcp
ufw enable
```

## 📞 技术支持

- 部署文档: `ALIYUN_DEPLOY.md`
- 项目文档: `README.md`
- 问题反馈: GitHub Issues
