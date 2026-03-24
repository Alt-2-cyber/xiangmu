#!/bin/bash

# 网站问题排查脚本

echo "============================================================"
echo "OmniTrust 网站问题排查"
echo "============================================================"
echo

# 1. 检查 Docker 服务
echo "[1] 检查 Docker 服务状态..."
systemctl status docker --no-pager
echo

# 2. 检查容器状态
echo "[2] 检查容器状态..."
docker ps -a
echo

# 3. 检查端口占用
echo "[3] 检查端口占用..."
echo "端口 80:"
netstat -tlnp | grep :80 || echo "未占用"
echo "端口 8080:"
netstat -tlnp | grep :8080 || echo "未占用"
echo

# 4. 检查防火墙
echo "[4] 检查防火墙状态..."
if command -v firewall-cmd &> /dev/null; then
    firewall-cmd --state
    firewall-cmd --list-ports
elif command -v ufw &> /dev/null; then
    ufw status
else
    echo "防火墙未安装"
fi
echo

# 5. 检查项目目录
echo "[5] 检查项目目录..."
if [ -d "/opt/omnitrust" ]; then
    echo "[OK] 项目目录存在"
    cd /opt/omnitrust
    ls -la
else
    echo "[错误] 项目目录不存在"
fi
echo

# 6. 检查 Docker Compose 配置
echo "[6] 检查 Docker Compose 配置..."
if [ -f "/opt/omnitrust/docker-compose.prod.yml" ]; then
    echo "[OK] docker-compose.prod.yml 存在"
    cd /opt/omnitrust
    docker-compose -f docker-compose.prod.yml ps
elif [ -f "/opt/omnitrust/docker-compose.yml" ]; then
    echo "[OK] docker-compose.yml 存在"
    cd /opt/omnitrust
    docker-compose ps
else
    echo "[错误] Docker Compose 配置文件不存在"
fi
echo

# 7. 检查容器日志
echo "[7] 检查容器日志（最近 50 行）..."
cd /opt/omnitrust
if [ -f docker-compose.prod.yml ]; then
    docker-compose -f docker-compose.prod.yml logs --tail=50
else
    docker-compose logs --tail=50
fi
echo

# 8. 测试本地访问
echo "[8] 测试本地访问..."
echo "测试前端 (端口 80):"
curl -I http://localhost 2>&1 | head -5
echo
echo "测试 API Gateway (端口 8080):"
curl -I http://localhost:8080 2>&1 | head -5
echo

# 9. 检查磁盘空间
echo "[9] 检查磁盘空间..."
df -h
echo

# 10. 检查内存使用
echo "[10] 检查内存使用..."
free -h
echo

echo "============================================================"
echo "排查完成"
echo "============================================================"
