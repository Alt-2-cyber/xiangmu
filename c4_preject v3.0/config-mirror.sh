#!/bin/bash

# 配置 Docker 镜像加速并重启服务

echo "============================================================"
echo "配置 Docker 镜像加速"
echo "============================================================"

# 1. 停止 Docker
echo "[1] 停止 Docker 服务..."
systemctl stop docker

# 2. 配置镜像加速
echo "[2] 配置镜像加速..."
mkdir -p /etc/docker

cat > /etc/docker/daemon.json << 'EOF'
{
  "registry-mirrors": [
    "https://docker.mirrors.ustc.edu.cn",
    "https://hub-mirror.c.163.com",
    "https://mirror.baidubce.com"
  ],
  "max-concurrent-downloads": 10,
  "log-driver": "json-file",
  "log-opts": {
    "max-size": "100m",
    "max-file": "3"
  }
}
EOF

echo "镜像加速配置:"
cat /etc/docker/daemon.json

# 3. 重启 Docker
echo "[3] 重启 Docker 服务..."
systemctl daemon-reload
systemctl start docker
systemctl enable docker

# 4. 验证配置
echo "[4] 验证 Docker 配置..."
docker info | grep -A 5 "Registry Mirrors"

# 5. 测试拉取镜像
echo "[5] 测试拉取镜像..."
docker pull hello-world

echo
echo "============================================================"
echo "配置完成！"
echo "============================================================"
echo "现在可以运行："
echo "  cd '/opt/omnitrust/c4_preject v2.0'"
echo "  docker-compose -f docker-compose.prod.yml up -d --build"
echo "============================================================"
