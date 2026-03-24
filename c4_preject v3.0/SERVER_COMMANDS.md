# 在阿里云服务器上执行以下命令

## 方式 1：直接创建并运行脚本（推荐）

```bash
# 创建部署脚本
cat > /root/deploy.sh << 'EOFSCRIPT'
#!/bin/bash
set -e

echo "============================================================"
echo "OmniTrust 安全平台 - 阿里云部署"
echo "============================================================"

GITHUB_REPO="https://github.com/Alt-2-cyber/xiangmu.git"
PROJECT_DIR="/opt/omnitrust"

# 检测系统
if [ -f /etc/redhat-release ]; then
    OS="centos"
    echo "[OK] CentOS 系统"
else
    OS="ubuntu"
    echo "[OK] Ubuntu 系统"
fi

# 安装 Git
echo "[1/8] 安装 Git..."
if ! command -v git &> /dev/null; then
    if [ "$OS" = "centos" ]; then
        yum install -y git
    else
        apt update && apt install -y git
    fi
fi

# 安装 Docker
echo "[2/8] 安装 Docker..."
if ! command -v docker &> /dev/null; then
    if [ "$OS" = "centos" ]; then
        yum install -y yum-utils
        yum-config-manager --add-repo https://mirrors.aliyun.com/docker-ce/linux/centos/docker-ce.repo
        yum install -y docker-ce docker-ce-cli containerd.io
    else
        apt update
        apt install -y apt-transport-https ca-certificates curl gnupg lsb-release
        curl -fsSL https://mirrors.aliyun.com/docker-ce/linux/ubuntu/gpg | gpg --dearmor -o /usr/share/keyrings/docker-archive-keyring.gpg
        echo "deb [arch=amd64 signed-by=/usr/share/keyrings/docker-archive-keyring.gpg] https://mirrors.aliyun.com/docker-ce/linux/ubuntu $(lsb_release -cs) stable" | tee /etc/apt/sources.list.d/docker.list > /dev/null
        apt update
        apt install -y docker-ce docker-ce-cli containerd.io
    fi
    systemctl start docker
    systemctl enable docker
fi

# 安装 Docker Compose
echo "[3/8] 安装 Docker Compose..."
if ! command -v docker-compose &> /dev/null; then
    curl -L "https://github.com/docker/compose/releases/download/v2.24.0/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
    chmod +x /usr/local/bin/docker-compose
fi

# 克隆项目
echo "[4/8] 克隆项目..."
if [ -d "$PROJECT_DIR" ]; then
    cd "$PROJECT_DIR"
    git pull
else
    git clone "$GITHUB_REPO" "$PROJECT_DIR"
    cd "$PROJECT_DIR"
fi

# 配置环境变量
echo "[5/8] 配置环境变量..."
if [ ! -f .env ]; then
    JWT_SECRET=$(openssl rand -base64 32)
    DB_PASSWORD=$(openssl rand -base64 16)
    cat > .env << EOF
JWT_SECRET=$JWT_SECRET
DB_PASSWORD=$DB_PASSWORD
DEPLOY_TIME=$(date '+%Y-%m-%d %H:%M:%S')
EOF
    echo "JWT Secret: $JWT_SECRET"
    echo "数据库密码: $DB_PASSWORD"
fi

# 配置防火墙
echo "[6/8] 配置防火墙..."
if [ "$OS" = "centos" ] && command -v firewall-cmd &> /dev/null; then
    firewall-cmd --permanent --add-port=80/tcp 2>/dev/null || true
    firewall-cmd --permanent --add-port=8080/tcp 2>/dev/null || true
    firewall-cmd --reload 2>/dev/null || true
fi

# 部署应用
echo "[7/8] 部署应用..."
if [ -f docker-compose.prod.yml ]; then
    COMPOSE_FILE="docker-compose.prod.yml"
else
    COMPOSE_FILE="docker-compose.yml"
fi

docker-compose -f "$COMPOSE_FILE" down 2>/dev/null || true
docker-compose -f "$COMPOSE_FILE" up -d --build

echo "[8/8] 等待服务启动..."
sleep 30
docker-compose -f "$COMPOSE_FILE" ps

SERVER_IP=$(curl -s ifconfig.me 2>/dev/null || echo "your-server-ip")
echo
echo "============================================================"
echo "部署完成！"
echo "============================================================"
echo "前端: http://$SERVER_IP"
echo "API:  http://$SERVER_IP:8080"
echo "账号: admin / admin123"
echo "============================================================"
EOFSCRIPT

# 添加执行权限
chmod +x /root/deploy.sh

# 运行部署脚本
/root/deploy.sh
```

## 方式 2：分步执行

```bash
# 1. 安装 Git
yum install -y git  # CentOS
# apt update && apt install -y git  # Ubuntu

# 2. 克隆项目
git clone https://github.com/Alt-2-cyber/xiangmu.git /opt/omnitrust
cd /opt/omnitrust

# 3. 安装 Docker
curl -fsSL https://get.docker.com | bash
systemctl start docker
systemctl enable docker

# 4. 安装 Docker Compose
curl -L "https://github.com/docker/compose/releases/download/v2.24.0/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
chmod +x /usr/local/bin/docker-compose

# 5. 配置环境变量
export JWT_SECRET=$(openssl rand -base64 32)
export DB_PASSWORD=$(openssl rand -base64 16)
echo "JWT_SECRET=$JWT_SECRET" > .env
echo "DB_PASSWORD=$DB_PASSWORD" >> .env

# 6. 启动服务
docker-compose -f docker-compose.prod.yml up -d

# 7. 查看状态
docker-compose -f docker-compose.prod.yml ps
```

## 常用命令

```bash
cd /opt/omnitrust

# 查看服务状态
docker-compose -f docker-compose.prod.yml ps

# 查看日志
docker-compose -f docker-compose.prod.yml logs -f

# 重启服务
docker-compose -f docker-compose.prod.yml restart

# 停止服务
docker-compose -f docker-compose.prod.yml down
```
