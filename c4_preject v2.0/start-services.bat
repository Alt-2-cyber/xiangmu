@echo off
echo ============================================================
echo OmniTrust 安全平台 - 后端服务启动脚本
echo ============================================================
echo.
echo 此脚本将启动所有后端微服务
echo 请确保基础设施（MySQL、Redis、OPA）已启动
echo.
pause

REM 初始化数据库
echo.
echo [步骤 1/6] 初始化数据库...
echo ------------------------------------------------------------
cd /d %~dp0policy-manager
if exist "src\main\resources\init-mysql.sql" (
    echo 正在初始化数据库...
    mysql -h 127.0.0.1 -u root -proot policy_db -e "source src/main/resources/init-mysql.sql" 2>nul
    if errorlevel 1 (
        echo [警告] 数据库初始化失败，可能已初始化
    ) else (
        echo [OK] 数据库初始化成功
    )
) else (
    echo [跳过] 未找到初始化脚本
)

echo.
echo [步骤 2/6] 启动 Policy Manager (端口 8081)...
echo ------------------------------------------------------------
echo 请在新终端窗口运行：
echo   cd %~dp0policy-manager
echo   mvn spring-boot:run
echo.
start "Policy Manager" cmd /k "cd /d %~dp0policy-manager && mvn spring-boot:run"

timeout /t 5 /nobreak >nul

echo.
echo [步骤 3/6] 启动 Blockchain Service (端口 8082)...
echo ------------------------------------------------------------
start "Blockchain Service" cmd /k "cd /d %~dp0blockchain-service && mvn spring-boot:run"

timeout /t 5 /nobreak >nul

echo.
echo [步骤 4/6] 启动 Attack Automation (端口 8083)...
echo ------------------------------------------------------------
start "Attack Automation" cmd /k "cd /d %~dp0attack-automation && mvn spring-boot:run"

timeout /t 5 /nobreak >nul

echo.
echo [步骤 5/6] 启动 Alert Service (端口 8084)...
echo ------------------------------------------------------------
start "Alert Service" cmd /k "cd /d %~dp0alert-service && mvn spring-boot:run"

timeout /t 5 /nobreak >nul

echo.
echo [步骤 6/6] 启动 API Gateway (端口 8080)...
echo ------------------------------------------------------------
start "API Gateway" cmd /k "cd /d %~dp0api-gateway && mvn spring-boot:run"

echo.
echo ============================================================
echo 所有服务启动命令已执行！
echo ============================================================
echo.
echo 服务启动顺序：
echo   1. Policy Manager    (8081) - 策略管理
echo   2. Blockchain        (8082) - 区块链存证
echo   3. Attack Automation (8083) - 攻防演练
echo   4. Alert Service     (8084) - 告警服务
echo   5. API Gateway       (8080) - API 网关
echo.
echo 请等待所有服务启动完成（约 2-3 分钟）
echo 然后访问前端：http://localhost:3000
echo.
echo 默认账号：admin / admin123
echo.

pause
