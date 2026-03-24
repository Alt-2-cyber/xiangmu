#!/bin/bash

# 正确的启动脚本 - 进入子目录

set -e

echo "============================================================"
echo "OmniTrust 服务启动"
echo "============================================================"

# 进入正确的项目目录
cd "/opt/omnitrust/c4_preject v2.0"
echo "当前目录: $(pwd)"

# 检查配置文件
if [ -f docker-compose.prod.yml ]; then
    COMPOSE_FILE="docker-compose.prod.yml"
    echo "[OK] 使用生产配置: $COMPOSE_FILE"
elif [ -f docker-compose.yml ]; then
    COMPOSE_FILE="docker-compose.yml"
    echo "[OK] 使用开发配置: $COMPOSE_FILE"
else
    echo "[错误] 未找到配置文件"
    exit 1
fi

# 配置环境变量
if [ ! -f .env ]; then
    echo "[配置] 生成环境变量..."
    JWT_SECRET=$(openssl rand -base64 32)
    DB_PASSWORD=$(openssl rand -base64 16)

    cat > .env << EOF
JWT_SECRET=$JWT_SECRET
DB_PASSWORD=$DB_PASSWORD
DEPLOY_TIME=$(date '+%Y-%m-%d %H:%M:%S')
EOF

    echo "========================================"
    echo "JWT Secret: $JWT_SECRET"
    echo "数据库密码: $DB_PASSWORD"
    echo "========================================"
else
    echo "[跳过] 环境变量已存在"
fi

# 停止旧服务
echo "[停止] 停止旧服务..."
docker-compose -f $COMPOSE_FILE down 2>/dev/null || true

# 启动服务
echo "[启动] 启动服务（需要几分钟）..."
docker-compose -f $COMPOSE_FILE up -d --build

# 等待启动
echo "[等待] 等待服务启动..."
sleep 30

# 检查状态
echo "[状态] 服务状态:"
docker-compose -f $COMPOSE_FILE ps

# 检查端口
echo
echo "[端口] 检查端口监听:"
sleep 10
netstat -tlnp | grep -E ':(80|8080|3306|6379)' || echo "端口未监听"

# 查看日志
echo
echo "[日志] 最近日志:"
docker-compose -f $COMPOSE_FILE logs --tail=30

# 测试访问
echo
echo "[测试] 测试本地访问:"
echo "前端 (80):"
curl -I http://localhost 2>&1 | head -3
echo
echo "API Gateway (8080):"
curl -I http://localhost:8080 2>&1 | head -3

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
echo "常用命令:"
echo "  查看状态: docker-compose -f $COMPOSE_FILE ps"
echo "  查看日志: docker-compose -f $COMPOSE_FILE logs -f"
echo "  重启服务: docker-compose -f $COMPOSE_FILE restart"
echo "============================================================"
