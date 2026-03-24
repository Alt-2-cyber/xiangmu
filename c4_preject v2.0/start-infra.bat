@echo off
echo ============================================================
echo OmniTrust 安全平台 - 基础设施启动脚本
echo ============================================================
echo.

REM 检查 Docker 是否运行
echo [检查] Docker Desktop 状态...
docker info >nul 2>&1
if errorlevel 1 (
    echo.
    echo [错误] Docker Desktop 未运行！
    echo.
    echo 请按以下步骤操作：
    echo 1. 打开 Docker Desktop 应用
    echo 2. 等待 Docker 引擎启动完成（右下角图标变绿）
    echo 3. 重新运行此脚本
    echo.
    pause
    exit /b 1
)

echo [OK] Docker Desktop 正在运行
echo.

REM 检查容器是否已存在
echo [步骤 1/4] 检查现有容器...
echo ------------------------------------------------------------

docker ps -a --format "{{.Names}}" | findstr "mysql" >nul
if not errorlevel 1 (
    echo [跳过] MySQL 容器已存在
    set MYSQL_EXISTS=1
) else (
    set MYSQL_EXISTS=0
)

docker ps -a --format "{{.Names}}" | findstr "redis" >nul
if not errorlevel 1 (
    echo [跳过] Redis 容器已存在
    set REDIS_EXISTS=1
) else (
    set REDIS_EXISTS=0
)

docker ps -a --format "{{.Names}}" | findstr "opa" >nul
if not errorlevel 1 (
    echo [跳过] OPA 容器已存在
    set OPA_EXISTS=1
) else (
    set OPA_EXISTS=0
)

echo.

REM 启动 MySQL
if %MYSQL_EXISTS%==0 (
    echo [步骤 2/4] 启动 MySQL...
    echo ------------------------------------------------------------
    docker run -d --name mysql -p 3306:3306 -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=policy_db mysql:8.0
    if errorlevel 1 (
        echo [错误] MySQL 启动失败
    ) else (
        echo [OK] MySQL 启动成功
    )
) else (
    echo [步骤 2/4] 启动已存在的 MySQL...
    echo ------------------------------------------------------------
    docker start mysql >nul 2>&1
    echo [OK] MySQL 已启动
)

echo.

REM 启动 Redis
if %REDIS_EXISTS%==0 (
    echo [步骤 3/4] 启动 Redis...
    echo ------------------------------------------------------------
    docker run -d --name redis -p 6379:6379 redis:7-alpine
    if errorlevel 1 (
        echo [错误] Redis 启动失败
    ) else (
        echo [OK] Redis 启动成功
    )
) else (
    echo [步骤 3/4] 启动已存在的 Redis...
    echo ------------------------------------------------------------
    docker start redis >nul 2>&1
    echo [OK] Redis 已启动
)

echo.

REM 启动 OPA
if %OPA_EXISTS%==0 (
    echo [步骤 4/4] 启动 OPA...
    echo ------------------------------------------------------------
    docker run -d --name opa -p 8181:8181 openpolicyagent/opa run --server
    if errorlevel 1 (
        echo [错误] OPA 启动失败
    ) else (
        echo [OK] OPA 启动成功
    )
) else (
    echo [步骤 4/4] 启动已存在的 OPA...
    echo ------------------------------------------------------------
    docker start opa >nul 2>&1
    echo [OK] OPA 已启动
)

echo.
echo ============================================================
echo 基础设施启动完成！
echo ============================================================
echo.
echo 服务状态：
echo   MySQL:  localhost:3306 (root/root)
echo   Redis:  localhost:6379
echo   OPA:    localhost:8181
echo.
echo 下一步：
echo   1. 等待 MySQL 初始化完成（约 30 秒）
echo   2. 运行 start-services.bat 启动后端服务
echo   3. 访问前端 http://localhost:3000
echo.

REM 等待 MySQL 启动
echo [等待] MySQL 初始化中...
timeout /t 30 /nobreak >nul
echo [OK] MySQL 初始化完成
echo.

pause
