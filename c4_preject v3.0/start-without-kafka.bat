@echo off
chcp 65001 >nul
echo ========================================
echo Starting Infrastructure Services (No Kafka)
echo ========================================

echo.
echo [1/2] Starting Memurai (Redis)...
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
echo [2/2] Starting Alert Service (without Kafka)...
echo Note: Alert Service may fail if it requires Kafka
start "Alert Service" java -Xms256m -Xmx512m -XX:+UseG1GC -jar "alert-service\target\alert-service-1.0.0.jar" --server.port=8084

echo Waiting 10 seconds for Alert Service to start...
timeout /t 10 /nobreak >nul

echo.
echo ========================================
echo Services started!
echo ========================================
echo.
echo Memurai (Redis): localhost:6379
echo Alert Service: localhost:8084
echo.
echo Note: Kafka is not running (source code version installed)
echo To use Kafka, download binary version from:
echo https://kafka.apache.org/downloads
echo.
pause
