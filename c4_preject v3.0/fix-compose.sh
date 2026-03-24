#!/bin/bash

# 修复 Docker Compose 段错误

echo "============================================================"
echo "修复 Docker Compose 段错误"
echo "============================================================"

# 1. 检查当前版本
echo "[1] 检查当前 Docker Compose 版本..."
docker-compose --version 2>&1 || echo "Docker Compose 损坏"

# 2. 卸载旧版本
echo "[2] 卸载旧版本..."
rm -f /usr/local/bin/docker-compose
rm -f /usr/bin/docker-compose

# 3. 重新安装稳定版本
echo "[3] 重新安装 Docker Compose..."

# 方式 1: 使用 pip 安装（推荐）
if command -v pip3 &> /dev/null; then
    echo "使用 pip3 安装..."
    pip3 install docker-compose
    ln -sf /usr/local/bin/docker-compose /usr/bin/docker-compose
# 方式 2: 使用 pip
elif command -v pip &> /dev/null; then
    echo "使用 pip 安装..."
    pip install docker-compose
    ln -sf /usr/local/bin/docker-compose /usr/bin/docker-compose
# 方式 3: 下载二进制文件
else
    echo "下载二进制文件..."
    # 使用更稳定的版本
    curl -L "https://github.com/docker/compose/releases/download/v2.20.0/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
    chmod +x /usr/local/bin/docker-compose
fi

# 4. 验证安装
echo "[4] 验证安装..."
docker-compose --version

# 5. 测试命令
echo "[5] 测试 Docker Compose..."
cd "/opt/omnitrust/c4_preject v2.0"
docker-compose config 2>&1 | head -20

echo
echo "============================================================"
echo "修复完成！"
echo "============================================================"
echo "现在可以运行："
echo "  docker-compose -f docker-compose.prod.yml up -d"
echo "============================================================"
