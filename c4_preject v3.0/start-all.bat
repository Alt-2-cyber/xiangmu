@echo off
echo ============================================================
echo OmniTrust 安全平台 - 完整启动脚本
echo ============================================================
echo.
echo 此脚本将启动所有服务（基础设施 + 后端 + 前端）
echo.

REM 步骤 1：启动基础设施
echo [步骤 1/3] 启动基础设施...
echo ============================================================
call start-infra.bat

echo.
echo [步骤 2/3] 启动后端服务...
echo ============================================================
call start-services.bat

echo.
echo [步骤 3/3] 启动前端...
echo ============================================================
cd /d %~dp0frontend
if not exist "node_modules" (
    echo 安装前端依赖...
    call npm install
)
echo.
echo 启动前端开发服务器...
start "Frontend" cmd /k "cd /d %~dp0frontend && npm run dev"

echo.
echo ============================================================
echo 所有服务启动完成！
echo ============================================================
echo.
echo 访问地址：
echo   前端:     http://localhost:3000
echo   API网关:  http://localhost:8080
echo.
echo 默认账号：admin / admin123
echo.
echo 提示：请等待所有服务启动完成（约 3-5 分钟）
echo.

pause
