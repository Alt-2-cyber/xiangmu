@echo off
echo ========================================
echo OmniTrust Service Startup Script
echo ========================================

set PROJECT_HOME=d:\table\c4_preject
set JAVA_OPTS=-Xms512m -Xmx1g -XX:+UseG1GC

echo.
echo [1/6] Starting API Gateway...
start "API Gateway" java %JAVA_OPTS% -jar "%PROJECT_HOME%\api-gateway\target\api-gateway-1.0.0.jar" --server.port=8080

timeout /t 10

echo [2/6] Starting Policy Manager...
start "Policy Manager" java %JAVA_OPTS% -jar "%PROJECT_HOME%\policy-manager\target\policy-manager-1.0.0.jar" --server.port=8081

timeout /t 10

echo [3/6] Starting Data Collector...
start "Data Collector" java %JAVA_OPTS% -jar "%PROJECT_HOME%\data-collector\target\data-collector-1.0.0-SNAPSHOT.jar" --server.port=8085

timeout /t 10

echo [4/6] Starting Blockchain Service...
start "Blockchain Service" java %JAVA_OPTS% -jar "%PROJECT_HOME%\blockchain-service\target\blockchain-service-1.0.0.jar" --server.port=8082

timeout /t 10

echo [5/6] Starting Alert Service...
start "Alert Service" java %JAVA_OPTS% -jar "%PROJECT_HOME%\alert-service\target\alert-service-1.0.0.jar" --server.port=8084

timeout /t 10

echo [6/6] Starting Attack Automation...
start "Attack Automation" java %JAVA_OPTS% -jar "%PROJECT_HOME%\attack-automation\target\attack-automation-1.0.0.jar" --server.port=8083

echo.
echo ========================================
echo All services started!
echo ========================================
echo.
echo Access URL: http://localhost
echo.
pause
