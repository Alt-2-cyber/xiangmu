#!/bin/bash

# OmniTrust 从 GitHub 克隆并部署到阿里云
# 使用方法: ./clone-and-deploy.sh

set -e

echo "============================================================"
echo "OmniTrust GitHub 克隆部署脚本"
echo "============================================================"
echo

# 配置变量
GITHUB_REPO="https://github.com/Alt-2-cyber/xiangmu.git"
PROJECT_DIR="/opt/omnitrust"
LOG_FILE="/var/log/omnitrust-deploy.log"

# 日志函数
log() {
    echo "[$(date '+%Y-%m-%d %H:%M:%S')] $1" | tee -a $LOG_FILE
}

# 检查 root 权限
if [ "$EUID" -ne 0 ]; then
    log "[错误] 请使用 root 用户运行此脚本"
    exit 1
fi

# 步骤 1: 检查系统
log "[步骤 1/9] 检查系统环境..."
if [ -f /etc/redhat-release ]; then
    OS="centos"
    PKG_MANAGER="yum"
    log "[OK] 检测到 CentOS 系统"
elif [ -f /etc/lsb-release ]; then
    OS="ubuntu"
    PKG_MANAGER="apt"
    log "[OK] 检测到 Ubuntu 系统"
else
    log "[错误] 不支持的操作系统"
    exit 1
fi

# 步骤 2: 安装 Git
log "[步骤 2/9] 安装 Git..."
if ! command -v git &> /dev/null; then
    if [ "$OS" = "centos" ]; then
        yum install -y git
    else
        apt update && apt install -y git
    fi
    log "[OK] Git 安装完成"
else
    log "[跳过] Git 已安装"
fi

# 步骤 3: 安装 Docker
log "[步骤 3/9] 安装 Docker..."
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
    log "[OK] Docker 安装完成"
else
    log "[跳过] Docker 已安装"
fi

# 步骤 4: 安装 Docker Compose
log "[步骤 4/9] 安装 Docker Compose..."
if ! command -v docker-compose &> /dev/null; then
    curl -L "https://github.com/docker/compose/releases/download/v2.24.0/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
    chmod +x /usr/local/bin/docker-compose
    log "[OK] Docker Compose 安装完成"
else
    log "[跳过] Docker Compose 已安装"
fi

# 步骤 5: 配置 Docker 镜像加速
log "[步骤 5/9] 配置 Docker 镜像加速..."
mkdir -p /etc/docker
if [ ! -f /etc/docker/daemon.json ] || ! grep -q "registry-mirrors" /etc/docker/daemon.json; then
    echo
    echo "请输入阿里云镜像加速地址（可选，按 Enter 跳过）："
    echo "示例: https://xxx.mirror.aliyuncs.com"
    read -r DOCKER_MIRROR

    if [ -n "$DOCKER_MIRROR" ]; then
        tee /etc/docker/daemon.json <<EOF
{
  "registry-mirrors": ["$DOCKER_MIRROR"]
}
EOF
        systemctl restart docker
        log "[OK] Docker 镜像加速配置完成"
    else
        log "[跳过] 未配置镜像加速"
    fi
else
    log "[跳过] Docker 镜像加速已配置"
fi

# 步骤 6: 克隆项目
log "[步骤 6/9] 从 GitHub 克隆项目..."
if [ -d "$PROJECT_DIR" ]; then
    log "[警告] 项目目录已存在"
    echo "是否删除现有目录并重新克隆？(y/n)"
    read -r CONFIRM
    if [ "$CONFIRM" = "y" ] || [ "$CONFIRM" = "Y" ]; then
        rm -rf "$PROJECT_DIR"
        log "[OK] 已删除现有目录"
    else
        log "[跳过] 使用现有目录"
        cd "$PROJECT_DIR"
        git pull
        log "[OK] 已更新代码"
    fi
fi

if [ ! -d "$PROJECT_DIR" ]; then
    git clone "$GITHUB_REPO" "$PROJECT_DIR"
    cd "$PROJECT_DIR"
    log "[OK] 项目克隆完成"
fi

# 步骤 7: 配置环境变量
log "[步骤 7/9] 配置环境变量..."
cd "$PROJECT_DIR"
if [ ! -f .env ]; then
    # 生成 JWT Secret
    JWT_SECRET=$(openssl rand -base64 32)

    # 生成数据库密码
    DB_PASSWORD=$(openssl rand -base64 16)

    tee .env <<EOF
# JWT Secret
JWT_SECRET=$JWT_SECRET

# 数据库密码
DB_PASSWORD=$DB_PASSWORD

# 部署时间
DEPLOY_TIME=$(date '+%Y-%m-%d %H:%M:%S')
EOF

    log "[OK] 环境变量配置完成"
    echo
    log "========================================"
    log "重要：请保存以下信息"
    log "========================================"
    log "JWT Secret: $JWT_SECRET"
    log "数据库密码: $DB_PASSWORD"
    log "========================================"
    echo
else
    log "[跳过] 环境变量已配置"
fi

# 步骤 8: 配置防火墙
log "[步骤 8/9] 配置防火墙..."
if [ "$OS" = "centos" ]; then
    if command -v firewall-cmd &> /dev/null; then
        firewall-cmd --permanent --add-port=80/tcp 2>/dev/null || true
        firewall-cmd --permanent --add-port=443/tcp 2>/dev/null || true
        firewall-cmd --permanent --add-port=8080/tcp 2>/dev/null || true
        firewall-cmd --reload 2>/dev/null || true
        log "[OK] 防火墙配置完成"
    else
        log "[跳过] firewalld 未安装"
    fi
else
    if command -v ufw &> /dev/null; then
        ufw allow 80/tcp 2>/dev/null || true
        ufw allow 443/tcp 2>/dev/null || true
        ufw allow 8080/tcp 2>/dev/null || true
        log "[OK] 防火墙配置完成"
    else
        log "[跳过] ufw 未安装"
    fi
fi

# 步骤 9: 部署应用
log "[步骤 9/9] 部署应用..."

# 检查 docker-compose.prod.yml 是否存在
if [ -f docker-compose.prod.yml ]; then
    COMPOSE_FILE="docker-compose.prod.yml"
    log "[OK] 使用生产环境配置"
elif [ -f docker-compose.yml ]; then
    COMPOSE_FILE="docker-compose.yml"
    log "[OK] 使用开发环境配置"
else
    log "[错误] 未找到 docker-compose 配置文件"
    exit 1
fi

# 停止旧服务
docker-compose -f "$COMPOSE_FILE" down 2>/dev/null || true

# 启动新服务
log "[等待] 正在构建和启动服务（可能需要几分钟）..."
docker-compose -f "$COMPOSE_FILE" up -d --build

# 等待服务启动
log "[等待] 服务启动中..."
sleep 30

# 检查服务状态
docker-compose -f "$COMPOSE_FILE" ps

log "[OK] 应用部署完成"

# 完成
echo
log "============================================================"
log "部署完成！"
log "============================================================"
echo

# 获取服务器 IP
SERVER_IP=$(curl -s ifconfig.me 2>/dev/null || echo "your-server-ip")

log "访问地址:"
log "  前端:     http://$SERVER_IP"
log "  API网关:  http://$SERVER_IP:8080"
echo
log "默认账号: admin / admin123"
log "请及时修改默认密码！"
echo
log "日志文件: $LOG_FILE"
log "项目目录: $PROJECT_DIR"
echo

# 保存部署信息
tee "$PROJECT_DIR/deploy-info.txt" <<EOF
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

log "部署信息已保存到: $PROJECT_DIR/deploy-info.txt"
echo

# 提示阿里云安全组配置
log "========================================"
log "重要：请在阿里云控制台配置安全组"
log "========================================"
log "需要开放的端口："
log "  - 80 (HTTP)"
log "  - 443 (HTTPS)"
log "  - 8080 (API Gateway)"
log "========================================"
echo
