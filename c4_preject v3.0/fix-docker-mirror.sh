#!/bin/bash
# Docker 镜像源配置脚本 - 解决镜像拉取超时问题
# 使用方法: sudo bash fix-docker-mirror.sh

set -e

echo "========================================"
echo "Docker 镜像源配置脚本"
echo "========================================"

# 检查是否以 root 权限运行
if [ "$EUID" -ne 0 ]; then
  echo "请使用 sudo 权限运行此脚本"
  exit 1
fi

# 停止 Docker 服务
echo "[1/6] 停止 Docker 服务..."
systemctl stop docker

# 创建配置目录
echo "[2/6] 创建 Docker 配置目录..."
mkdir -p /etc/docker

# 备份现有配置
echo "[3/6] 检查并备份现有配置..."
if [ -f /etc/docker/daemon.json ]; then
  cp /etc/docker/daemon.json /etc/docker/daemon.json.backup.$(date +%Y%m%d_%H%M%S)
  echo "已备份原有配置"
else
  echo "未发现现有配置文件"
fi

# 写入新配置 - 使用阿里云镜像源
echo "[4/6] 写入镜像源配置..."
tee /etc/docker/daemon.json <<-'EOF'
{
  "registry-mirrors": [
    "https://registry.cn-hangzhou.aliyuncs.com",
    "https://mirror.ccs.tencentyun.com",
    "https://docker.mirrors.ustc.edu.cn",
    "https://hub-mirror.c.163.com",
    "https://registry.docker-cn.com"
  ],
  "max-concurrent-downloads": 10,
  "log-driver": "json-file",
  "log-opts": {
    "max-size": "100m",
    "max-file": "3"
  }
}
EOF

echo "配置内容:"
cat /etc/docker/daemon.json

# 启动 Docker 服务
echo "[5/6] 启动 Docker 服务..."
systemctl daemon-reload
systemctl start docker
systemctl enable docker

# 等待 Docker 启动
sleep 5

# 验证配置
echo "[6/6] 验证 Docker 配置..."
docker info | grep -A 5 "Registry Mirrors"

echo ""
echo "========================================"
echo "Docker 镜像源配置完成!"
echo "========================================"
echo ""
echo "现在可以重新运行部署命令:"
echo "docker-compose -f docker-compose.prod.yml up -d"
