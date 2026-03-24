@echo off
echo ========================================
echo 停止所有 OmniTrust 服务
echo ========================================

echo 停止 Java 服务...
taskkill /FI "WINDOWTITLE eq API Gateway*" /F
taskkill /FI "WINDOWTITLE eq Policy Manager*" /F
taskkill /FI "WINDOWTITLE eq Data Collector*" /F
taskkill /FI "WINDOWTITLE eq Blockchain Service*" /F
taskkill /FI "WINDOWTITLE eq Alert Service*" /F
taskkill /FI "WINDOWTITLE eq Attack Automation*" /F

echo.
echo 所有服务已停止
echo ========================================
pause
