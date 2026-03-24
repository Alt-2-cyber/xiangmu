#!/bin/bash

# 修复 Docker Compose 权限并启动服务

echo "============================================================"
echo "修复 Docker Compose 权限并启动服务"
echo "============================================================"

# 1. 修复 Docker Compose 权限
echo "[1] 修复 Docker Compose 权限..."
chmod +x /usr/local/bin/docker-compose
docker-compose --version

# 2. 检查项目目录
echo "[2] 检查项目目录..."
cd /opt/omnitrust
pwd
ls -la

# 3. 检查配置文件
echo "[3] 检查配置文件..."
if [ -f docker-compose.prod.yml ]; then
    echo "[OK] docker-compose.prod.yml 存在"
    COMPOSE_FILE="docker-compose.prod.yml"
elif [ -f docker-compose.yml ]; then
    echo "[OK] docker-compose.yml 存在"
    COMPOSE_FILE="docker-compose.yml"
else
    echo "[错误] 未找到配置文件"
    echo "当前目录内容："
    ls -la
    exit 1
fi

# 4. 配置环境变量
echo "[4] 配置环境变量..."
if [ ! -f .env ]; then
    JWT_SECRET=$(openssl rand -base64 32)
    DB_PASSWORD=$(openssl rand -base64 16)
    cat > .env << EOF
JWT_SECRET=$JWT_SECRET
DB_PASSWORD=$DB_PASSWORD
DEPLOY_TIME=$(date '+%Y-%m-%d %H:%M:%S')
EOF
    echo "[OK] 环境变量已配置"
    echo "JWT Secret: $JWT_SECRET"
    echo "数据库密码: $DB_PASSWORD"
else
    echo "[跳过] 环境变量已存在"
fi

# 5. 启动服务
echo "[5] 启动服务..."
echo "这可能需要几分钟时间..."

# 停止旧服务
docker-compose -f $COMPOSE_FILE down 2>/dev/null || true

# 启动新服务
docker-compose -f $COMPOSE_FILE up -d --build

# 6. 等待服务启动
echo "[6] 等待服务启动..."
sleep 30

# 7. 检查服务状态
echo "[7] 检查服务状态..."
docker-compose -f $COMPOSE_FILE ps

# 8. 检查端口
echo "[8] 检查端口..."
sleep 10
netstat -tlnp | grep -E ':(80|8080)' || echo "端口未监听"

# 9. 查看日志
echo "[9] 查看服务日志..."
docker-compose -f $COMPOSE_FILE logs --tail=50

# 10. 测试访问
echo "[10] 测试本地访问..."
curl -I http://localhost 2>&1 | head -5
curl -I http://localhost:8080 2>&1 | head -5

# 完成
SERVER_IP=$(curl -s ifconfig.me 2>/dev/null || echo "your-server-ip")
echo
echo "============================================================"
echo "部署完成！"
echo "============================================================"
echo "前端: http://$SERVER_IP"
echo "API:  http://$SERVER_IP:8080"
echo "账号: admin / admin123"
echo "============================================================"
echo
echo "如果网站还是打不开，请检查："
echo "1. 阿里云安全组是否开放端口 80 和 8080"
echo "2. 查看详细日志: docker-compose -f $COMPOSE_FILE logs -f"
echo "============================================================"
