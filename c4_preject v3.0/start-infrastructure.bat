@echo off
chcp 65001 >nul
echo ========================================
echo Starting Infrastructure Services
echo ========================================

set KAFKA_HOME=C:\Kafka\kafka_2.13-4.2.0\kafka_2.13-4.2.0

echo.
echo [1/4] Starting Memurai (Redis)...
net start Memurai 2>nul
if %errorlevel% equ 0 (
    echo Memurai started successfully
) else (
    echo Memurai may already be running or not installed as service
    echo Trying to start manually...
    start "Memurai" "C:\Program Files\Memurai\memurai.exe" "C:\Program Files\Memurai\memurai.conf"
)

echo Waiting 3 seconds...
timeout /t 3 /nobreak >nul

echo.
echo [2/4] Checking Kafka KRaft storage...

REM Check if Kafka storage is already formatted
if not exist "%KAFKA_HOME%\kraft-combined-logs" (
    echo Kafka storage not formatted. Formatting...
    echo.
    
    REM Generate cluster ID
    for /f "delims=" %%i in ('"%KAFKA_HOME%\bin\windows\kafka-storage.bat" random-uuid') do set CLUSTER_ID=%%i
    
    echo Cluster ID: %CLUSTER_ID%
    echo.
    
    REM Format storage
    echo Formatting Kafka storage...
    call "%KAFKA_HOME%\bin\windows\kafka-storage.bat" format -t %CLUSTER_ID% -c "%KAFKA_HOME%\config\server.properties"
    
    echo.
    echo Kafka storage formatted successfully.
) else (
    echo Kafka storage already formatted.
)

echo.
echo [3/4] Starting Kafka (KRaft mode)...
start "Kafka" "%KAFKA_HOME%\bin\windows\kafka-server-start.bat" "%KAFKA_HOME%\config\server.properties"

echo Waiting 15 seconds for Kafka to start...
timeout /t 15 /nobreak >nul

echo.
echo [4/4] Checking Kafka status...
netstat -ano | findstr ":9092" >nul
if %errorlevel% equ 0 (
    echo [OK] Kafka is running on port 9092
) else (
    echo [WARNING] Kafka may not be running. Check the Kafka window for errors.
)

echo.
echo ========================================
echo Infrastructure services started!
echo ========================================
echo.
echo Memurai (Redis): localhost:6379
echo Kafka: localhost:9092
echo.
echo Note: Kafka 4.x uses KRaft mode (no Zookeeper needed)
echo.
pause
