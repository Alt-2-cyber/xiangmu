@echo off
echo ========================================
echo Restart API Gateway
echo ========================================

echo Stopping existing API Gateway...
taskkill /F /FI "WINDOWTITLE eq API Gateway*" 2>nul

echo.
echo Waiting 3 seconds...
timeout /t 3

echo.
echo Starting API Gateway...
cd /d d:\table\c4_preject
start "API Gateway" java -Xms512m -Xmx1g -XX:+UseG1GC -jar "api-gateway\target\api-gateway-1.0.0.jar" --server.port=8080

echo.
echo ========================================
echo API Gateway restarted!
echo ========================================
echo.
echo Access: http://localhost:8080/actuator/health
echo.
pause
