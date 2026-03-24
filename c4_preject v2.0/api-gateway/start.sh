#!/bin/bash

echo "============================================================"
echo "OmniTrust API Gateway 启动脚本"
echo "============================================================"
echo

# 检查 Java 是否安装
if ! command -v java &> /dev/null; then
    echo "[错误] 未找到 Java，请先安装 Java 17+"
    exit 1
fi

# 设置环境变量（可选）
# export JWT_SECRET="your-secret-key"
# export RATE_LIMIT_RPS=100

echo "[信息] 正在启动 API Gateway..."
echo

# 启动应用
java -jar target/api-gateway-1.0.0.jar
