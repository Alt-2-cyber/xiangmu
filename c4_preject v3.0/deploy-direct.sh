#!/bin/bash

# OmniTrust 阿里云一键部署脚本
# GitHub: https://github.com/Alt-2-cyber/xiangmu

set -e

echo "============================================================"
echo "OmniTrust 安全平台 - 阿里云部署"
echo "============================================================"
echo

# 配置
GITHUB_REPO="https://github.com/Alt-2-cyber/xiangmu.git"
PROJECT_DIR="/opt/omnitrust"

# 检查 root 权限
if [ "$EUID" -ne 0 ]; then
    echo "[错误] 请使用 root 用户运行"
    exit 1
fi

# 检测系统
echo "[步骤 1/8] 检测系统..."
if [ -f /etc/redhat-release ]; then
    OS="centos"
    PKG_INSTALL="yum install -y"
    echo "[OK] CentOS 系统"
else
    OS="ubuntu"
    PKG_INSTALL="apt update && apt install -y"
    echo "[OK] Ubuntu 系统"
fi

# 安装 Git
echo "[步骤 2/8] 安装 Git..."
if ! command -v git &> /dev/null; then
    $PKG_INSTALL git
    echo "[OK] Git 安装完成"
else
    echo "[跳过] Git 已安装"
fi

# 安装 Docker
echo "[步骤 3/8] 安装 Docker..."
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
    echo "[OK] Docker 安装完成"
else
    echo "[跳过] Docker 已安装"
fi

# 安装 Docker Compose
echo "[步骤 4/8] 安装 Docker Compose..."
if ! command -v docker-compose &> /dev/null; then
    curl -L "https://github.com/docker/compose/releases/download/v2.24.0/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
    chmod +x /usr/local/bin/docker-compose
    echo "[OK] Docker Compose 安装完成"
else
    echo "[跳过] Docker Compose 已安装"
fi

# 克隆项目
echo "[步骤 5/8] 从 GitHub 克隆项目..."
if [ -d "$PROJECT_DIR" ]; then
    echo "[警告] 项目目录已存在"
    cd "$PROJECT_DIR"
    git pull
    echo "[OK] 代码已更新"
else
    git clone "$GITHUB_REPO" "$PROJECT_DIR"
    cd "$PROJECT_DIR"
    echo "[OK] 项目克隆完成"
fi

# 配置环境变量
echo "[步骤 6/8] 配置环境变量..."
cd "$PROJECT_DIR"
if [ ! -f .env ]; then
    JWT_SECRET=$(openssl rand -base64 32)
    DB_PASSWORD=$(openssl rand -base64 16)

    cat > .env << EOF
JWT_SECRET=$JWT_SECRET
DB_PASSWORD=$DB_PASSWORD
DEPLOY_TIME=$(date '+%Y-%m-%d %H:%M:%S')
EOF

    echo "[OK] 环境变量配置完成"
    echo
    echo "========================================"
    echo "重要信息（请保存）："
    echo "========================================"
    echo "JWT Secret: $JWT_SECRET"
    echo "数据库密码: $DB_PASSWORD"
    echo "========================================"
    echo
else
    echo "[跳过] 环境变量已配置"
fi

# 配置防火墙
echo "[步骤 7/8] 配置防火墙..."
if [ "$OS" = "centos" ] && command -v firewall-cmd &> /dev/null; then
    firewall-cmd --permanent --add-port=80/tcp 2>/dev/null || true
    firewall-cmd --permanent --add-port=443/tcp 2>/dev/null || true
    firewall-cmd --permanent --add-port=8080/tcp 2>/dev/null || true
    firewall-cmd --reload 2>/dev/null || true
    echo "[OK] 防火墙配置完成"
elif [ "$OS" = "ubuntu" ] && command -v ufw &> /dev/null; then
    ufw allow 80/tcp 2>/dev/null || true
    ufw allow 443/tcp 2>/dev/null || true
    ufw allow 8080/tcp 2>/dev/null || true
    echo "[OK] 防火墙配置完成"
else
    echo "[跳过] 防火墙未安装"
fi

# 部署应用
echo "[步骤 8/8] 部署应用..."

# 检查配置文件
if [ -f docker-compose.prod.yml ]; then
    COMPOSE_FILE="docker-compose.prod.yml"
    echo "[OK] 使用生产环境配置"
elif [ -f docker-compose.yml ]; then
    COMPOSE_FILE="docker-compose.yml"
    echo "[OK] 使用开发环境配置"
else
    echo "[错误] 未找到 docker-compose 配置文件"
    exit 1
fi

# 停止旧服务
docker-compose -f "$COMPOSE_FILE" down 2>/dev/null || true

# 启动新服务
echo "[等待] 正在构建和启动服务（约需 5-10 分钟）..."
docker-compose -f "$COMPOSE_FILE" up -d --build

# 等待服务启动
echo "[等待] 服务启动中..."
sleep 30

# 检查服务状态
docker-compose -f "$COMPOSE_FILE" ps

echo "[OK] 应用部署完成"

# 完成
echo
echo "============================================================"
echo "部署完成！"
echo "============================================================"
echo

# 获取服务器 IP
SERVER_IP=$(curl -s ifconfig.me 2>/dev/null || echo "your-server-ip")

echo "访问地址："
echo "  前端:     http://$SERVER_IP"
echo "  API网关:  http://$SERVER_IP:8080"
echo
echo "默认账号: admin / admin123"
echo "请及时修改默认密码！"
echo

# 保存部署信息
cat > "$PROJECT_DIR/deploy-info.txt" << EOF
部署时间: $(date '+%Y-%m-%d %H:%M:%S')
服务器 IP: $SERVER_IP
GitHub 仓库: $GITHUB_REPO
项目目录: $PROJECT_DIR
配置文件: $COMPOSE_FILE
EOF

if [ -f .env ]; then
    echo "JWT Secret: $(grep JWT_SECRET .env | cut -d'=' -f2)" >> "$PROJECT_DIR/deploy-info.txt"
    echo "数据库密码: $(grep DB_PASSWORD .env | cut -d'=' -f2)" >> "$PROJECT_DIR/deploy-info.txt"
fi

echo "部署信息已保存: $PROJECT_DIR/deploy-info.txt"
echo

echo "========================================"
echo "重要：请在阿里云控制台配置安全组"
echo "========================================"
echo "需要开放的端口："
echo "  - 80 (HTTP)"
echo "  - 443 (HTTPS)"
echo "  - 8080 (API Gateway)"
echo "========================================"
