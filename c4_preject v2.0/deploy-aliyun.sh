#!/bin/bash

# OmniTrust 阿里云部署脚本
# 使用方法: ./deploy-aliyun.sh

set -e

echo "============================================================"
echo "OmniTrust 阿里云部署脚本"
echo "============================================================"
echo

# 配置变量
PROJECT_DIR="/opt/omnitrust"
BACKUP_DIR="/opt/backups"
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
log "[步骤 1/8] 检查系统环境..."
if [ -f /etc/redhat-release ]; then
    OS="centos"
    PKG_MANAGER="yum"
elif [ -f /etc/lsb-release ]; then
    OS="ubuntu"
    PKG_MANAGER="apt"
else
    log "[错误] 不支持的操作系统"
    exit 1
fi
log "[OK] 操作系统: $OS"

# 步骤 2: 安装 Docker
log "[步骤 2/8] 安装 Docker..."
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

# 步骤 3: 安装 Docker Compose
log "[步骤 3/8] 安装 Docker Compose..."
if ! command -v docker-compose &> /dev/null; then
    curl -L "https://github.com/docker/compose/releases/download/v2.24.0/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
    chmod +x /usr/local/bin/docker-compose
    log "[OK] Docker Compose 安装完成"
else
    log "[跳过] Docker Compose 已安装"
fi

# 步骤 4: 配置 Docker 镜像加速
log "[步骤 4/8] 配置 Docker 镜像加速..."
mkdir -p /etc/docker
if [ ! -f /etc/docker/daemon.json ]; then
    read -p "请输入阿里云镜像加速地址 (如: https://xxx.mirror.aliyuncs.com): " DOCKER_MIRROR
    tee /etc/docker/daemon.json <<EOF
{
  "registry-mirrors": ["$DOCKER_MIRROR"]
}
EOF
    systemctl restart docker
    log "[OK] Docker 镜像加速配置完成"
else
    log "[跳过] Docker 镜像加速已配置"
fi

# 步骤 5: 创建项目目录
log "[步骤 5/8] 创建项目目录..."
mkdir -p $PROJECT_DIR
mkdir -p $BACKUP_DIR
log "[OK] 项目目录创建完成"

# 步骤 6: 配置环境变量
log "[步骤 6/8] 配置环境变量..."
cd $PROJECT_DIR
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
    log "[重要] JWT Secret: $JWT_SECRET"
    log "[重要] 数据库密码: $DB_PASSWORD"
else
    log "[跳过] 环境变量已配置"
fi

# 步骤 7: 配置防火墙
log "[步骤 7/8] 配置防火墙..."
if [ "$OS" = "centos" ]; then
    if command -v firewall-cmd &> /dev/null; then
        firewall-cmd --permanent --add-port=80/tcp
        firewall-cmd --permanent --add-port=443/tcp
        firewall-cmd --permanent --add-port=8080/tcp
        firewall-cmd --reload
        log "[OK] 防火墙配置完成"
    fi
else
    if command -v ufw &> /dev/null; then
        ufw allow 80/tcp
        ufw allow 443/tcp
        ufw allow 8080/tcp
        log "[OK] 防火墙配置完成"
    fi
fi

# 步骤 8: 部署应用
log "[步骤 8/8] 部署应用..."
if [ -f docker-compose.prod.yml ]; then
    # 停止旧服务
    docker-compose -f docker-compose.prod.yml down 2>/dev/null || true

    # 启动新服务
    docker-compose -f docker-compose.prod.yml up -d --build

    # 等待服务启动
    log "[等待] 服务启动中..."
    sleep 30

    # 检查服务状态
    docker-compose -f docker-compose.prod.yml ps

    log "[OK] 应用部署完成"
else
    log "[错误] 未找到 docker-compose.prod.yml"
    exit 1
fi

# 完成
echo
log "============================================================"
log "部署完成！"
log "============================================================"
echo
log "访问地址:"
log "  前端:     http://$(curl -s ifconfig.me)"
log "  API网关:  http://$(curl -s ifconfig.me):8080"
echo
log "默认账号: admin / admin123"
log "请及时修改默认密码！"
echo
log "日志文件: $LOG_FILE"
log "备份目录: $BACKUP_DIR"
echo

# 保存部署信息
tee $PROJECT_DIR/deploy-info.txt <<EOF
部署时间: $(date '+%Y-%m-%d %H:%M:%S')
服务器 IP: $(curl -s ifconfig.me)
JWT Secret: $(grep JWT_SECRET .env | cut -d'=' -f2)
数据库密码: $(grep DB_PASSWORD .env | cut -d'=' -f2)
EOF

log "部署信息已保存到: $PROJECT_DIR/deploy-info.txt"
