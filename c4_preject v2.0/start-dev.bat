@echo off
echo ============================================================
echo OmniTrust 安全平台 - 快速启动脚本
echo ============================================================
echo.

echo [步骤 1/3] 启动基础设施...
echo ------------------------------------------------------------

REM 检查 Docker 是否运行
docker info >nul 2>&1
if errorlevel 1 (
    echo [错误] Docker 未运行，请先启动 Docker Desktop
    pause
    exit /b 1
)

REM 启动 MySQL
echo 启动 MySQL...
docker run -d --name omnitrust-mysql -p 3306:3306 -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=policy_db mysql:8.0 >nul 2>&1
if errorlevel 1 (
    echo MySQL 容器已存在或启动失败
)

REM 启动 Redis
echo 启动 Redis...
docker run -d --name omnitrust-redis -p 6379:6379 redis:7-alpine >nul 2>&1
if errorlevel 1 (
    echo Redis 容器已存在或启动失败
)

REM 启动 OPA
echo 启动 OPA...
docker run -d --name omnitrust-opa -p 8181:8181 openpolicyagent/opa run --server >nul 2>&1
if errorlevel 1 (
    echo OPA 容器已存在或启动失败
)

echo.
echo [步骤 2/3] 启动后端服务...
echo ------------------------------------------------------------
echo 请在新终端窗口中启动以下服务:
echo.
echo   终端 1: cd policy-manager ^&^& mvn spring-boot:run
echo   终端 2: cd blockchain-service ^&^& mvn spring-boot:run
echo   终端 3: cd attack-automation ^&& mvn spring-boot:run
echo   终端 4: cd alert-service ^&^& mvn spring-boot:run
echo   终端 5: cd api-gateway ^&^& mvn spring-boot:run
echo.

pause

echo.
echo [步骤 3/3] 启动前端...
echo ------------------------------------------------------------
cd frontend
if not exist "node_modules" (
    echo 安装前端依赖...
    call npm install
)
echo 启动前端开发服务器...
call npm run dev

pause
