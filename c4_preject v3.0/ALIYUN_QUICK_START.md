# 阿里云服务器部署指南

## 🚀 快速部署（3 步完成）

### 步骤 1：连接服务器

```bash
ssh root@your-server-ip
```

### 步骤 2：下载并运行部署脚本

```bash
# 下载部署脚本
curl -o clone-and-deploy.sh https://raw.githubusercontent.com/Alt-2-cyber/xiangmu/main/clone-and-deploy.sh

# 添加执行权限
chmod +x clone-and-deploy.sh

# 运行部署脚本
./clone-and-deploy.sh
```

### 步骤 3：配置阿里云安全组

在阿里云控制台添加安全组规则：

| 端口范围 | 协议 | 授权对象 | 说明 |
|---------|------|---------|------|
| 80/80 | TCP | 0.0.0.0/0 | HTTP |
| 443/443 | TCP | 0.0.0.0/0 | HTTPS |
| 8080/8080 | TCP | 0.0.0.0/0 | API Gateway |

## 📋 详细步骤

### 1. 准备服务器

**推荐配置：**
- CPU: 4 核
- 内存: 8 GB
- 硬盘: 100 GB
- 操作系统: CentOS 7.9 或 Ubuntu 20.04

### 2. 连接服务器

```bash
ssh root@your-server-ip
```

### 3. 手动部署（如果脚本失败）

#### 3.1 安装 Git

```bash
# CentOS
yum install -y git

# Ubuntu
apt update && apt install -y git
```

#### 3.2 克隆项目

```bash
git clone https://github.com/Alt-2-cyber/xiangmu.git /opt/omnitrust
cd /opt/omnitrust
```

#### 3.3 安装 Docker

```bash
# CentOS
yum install -y yum-utils
yum-config-manager --add-repo https://mirrors.aliyun.com/docker-ce/linux/centos/docker-ce.repo
yum install -y docker-ce docker-ce-cli containerd.io
systemctl start docker
systemctl enable docker

# Ubuntu
curl -fsSL https://get.docker.com | bash
systemctl start docker
systemctl enable docker
```

#### 3.4 安装 Docker Compose

```bash
curl -L "https://github.com/docker/compose/releases/download/v2.24.0/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
chmod +x /usr/local/bin/docker-compose
```

#### 3.5 配置环境变量

```bash
cd /opt/omnitrust

# 生成 JWT Secret
export JWT_SECRET=$(openssl rand -base64 32)

# 生成数据库密码
export DB_PASSWORD=$(openssl rand -base64 16)

# 创建 .env 文件
cat > .env << EOF
JWT_SECRET=$JWT_SECRET
DB_PASSWORD=$DB_PASSWORD
EOF

# 保存密码信息
echo "JWT Secret: $JWT_SECRET" > deploy-info.txt
echo "DB Password: $DB_PASSWORD" >> deploy-info.txt
cat deploy-info.txt
```

#### 3.6 启动服务

```bash
# 使用生产配置
docker-compose -f docker-compose.prod.yml up -d

# 或使用开发配置
docker-compose up -d
```

#### 3.7 查看状态

```bash
# 查看服务状态
docker-compose -f docker-compose.prod.yml ps

# 查看日志
docker-compose -f docker-compose.prod.yml logs -f
```

## 🔧 常用命令

### 服务管理

```bash
cd /opt/omnitrust

# 查看状态
docker-compose -f docker-compose.prod.yml ps

# 查看日志
docker-compose -f docker-compose.prod.yml logs -f

# 重启服务
docker-compose -f docker-compose.prod.yml restart

# 停止服务
docker-compose -f docker-compose.prod.yml down

# 更新代码并重启
git pull
docker-compose -f docker-compose.prod.yml up -d --build
```

### 查看特定服务日志

```bash
# API Gateway 日志
docker-compose -f docker-compose.prod.yml logs -f api-gateway

# Policy Manager 日志
docker-compose -f docker-compose.prod.yml logs -f policy-manager

# 前端日志
docker-compose -f docker-compose.prod.yml logs -f frontend
```

## 🐛 故障排查

### 1. 检查服务状态

```bash
# 查看所有容器
docker ps -a

# 查看容器详情
docker inspect omnitrust-api-gateway

# 查看容器资源使用
docker stats
```

### 2. 查看日志

```bash
# 查看所有日志
docker-compose -f docker-compose.prod.yml logs

# 实时查看日志
docker-compose -f docker-compose.prod.yml logs -f

# 查看最近 100 行日志
docker-compose -f docker-compose.prod.yml logs --tail=100
```

### 3. 重启服务

```bash
# 重启单个服务
docker-compose -f docker-compose.prod.yml restart api-gateway

# 重启所有服务
docker-compose -f docker-compose.prod.yml restart

# 重新构建并启动
docker-compose -f docker-compose.prod.yml up -d --build
```

### 4. 清理资源

```bash
# 清理未使用的镜像
docker image prune -a

# 清理未使用的容器
docker container prune

# 清理所有未使用资源
docker system prune -a
```

## 🔐 安全配置

### 1. 修改默认密码

```bash
# 进入 MySQL 容器
docker exec -it omnitrust-mysql mysql -u root -p

# 修改密码
ALTER USER 'root'@'localhost' IDENTIFIED BY 'new-strong-password';
FLUSH PRIVILEGES;
EXIT;

# 更新 .env 文件
sed -i 's/DB_PASSWORD=.*/DB_PASSWORD=new-strong-password/' .env

# 重启服务
docker-compose -f docker-compose.prod.yml restart
```

### 2. 配置 HTTPS（可选）

```bash
# 安装 Certbot
yum install -y certbot  # CentOS
# apt install -y certbot  # Ubuntu

# 获取证书（需要先停止 80 端口）
docker-compose -f docker-compose.prod.yml stop frontend
certbot certonly --standalone -d your-domain.com
docker-compose -f docker-compose.prod.yml start frontend

# 配置 Nginx SSL（需要修改 frontend/nginx.conf）
```

### 3. 配置防火墙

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
ufw enable
```

## 📊 性能优化

### 1. JVM 调优

编辑 `docker-compose.prod.yml`：

```yaml
services:
  api-gateway:
    environment:
      - JAVA_OPTS=-Xms1g -Xmx2g -XX:+UseG1GC
```

### 2. MySQL 调优

编辑 `mysql.cnf`：

```ini
[mysqld]
innodb_buffer_pool_size=2G
max_connections=1000
```

### 3. Redis 调优

```yaml
services:
  redis:
    command:
      - redis-server
      - --maxmemory 1gb
```

## 🔄 备份策略

### 数据库备份

```bash
# 创建备份目录
mkdir -p /opt/backups

# 备份 MySQL
docker exec omnitrust-mysql mysqldump -u root -p policy_db > /opt/backups/mysql_$(date +%Y%m%d).sql

# 设置定时备份
crontab -e
# 添加：每天凌晨 2 点备份
0 2 * * * docker exec omnitrust-mysql mysqldump -u root -p'password' policy_db > /opt/backups/mysql_$(date +\%Y\%m\%d).sql
```

## 📝 部署检查清单

### 部署前
- [ ] 服务器配置满足要求（4核8G）
- [ ] 可以连接到服务器
- [ ] 有 root 权限

### 部署后
- [ ] 所有容器正常运行
- [ ] 前端可以访问（http://server-ip）
- [ ] API 可以访问（http://server-ip:8080）
- [ ] 可以正常登录（admin/admin123）
- [ ] 阿里云安全组已配置

### 安全检查
- [ ] 默认密码已修改
- [ ] JWT Secret 已更新
- [ ] 防火墙已配置
- [ ] 定期备份已设置

## 📞 获取帮助

- 查看部署信息: `cat /opt/omnitrust/deploy-info.txt`
- 查看日志: `docker-compose logs -f`
- GitHub 仓库: https://github.com/Alt-2-cyber/xiangmu

## 🎯 访问地址

部署完成后：

- **前端**: http://your-server-ip
- **API 网关**: http://your-server-ip:8080
- **默认账号**: admin / admin123

**请及时修改默认密码！**
