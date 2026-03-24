@echo off
chcp 65001 >nul
echo ========================================
echo Starting Alert Service
echo ========================================

echo.
echo Checking if infrastructure is running...

echo.
echo Starting Alert Service on port 8084...
start "Alert Service" java -Xms256m -Xmx512m -XX:+UseG1GC -jar "alert-service\target\alert-service-1.0.0.jar" --server.port=8084

echo.
echo Waiting 10 seconds for Alert Service to start...
timeout /t 10 /nobreak >nul

echo.
echo ========================================
echo Alert Service started!
echo ========================================
echo.
echo Alert Service: http://localhost:8084
echo Health Check: http://localhost:8084/actuator/health
echo.
pause
