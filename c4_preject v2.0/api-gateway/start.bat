@echo off
echo ============================================================
echo OmniTrust API Gateway 启动脚本
echo ============================================================
echo.

REM 检查 Java 是否安装
java -version >nul 2>&1
if errorlevel 1 (
    echo [错误] 未找到 Java，请先安装 Java 17+
    pause
    exit /b 1
)

REM 设置环境变量（可选）
REM set JWT_SECRET=your-secret-key
REM set RATE_LIMIT_RPS=100

echo [信息] 正在启动 API Gateway...
echo.

REM 启动应用
java -jar target\api-gateway-1.0.0.jar

pause