@echo off
setlocal enabledelayedexpansion

set "PROJECT_HOME=D:\table\c4_preject"

echo ========================================
echo OmniTrust one-click start (frontend + backend)
echo ========================================

if not exist "%PROJECT_HOME%" (
  echo [ERROR] Project path not found: %PROJECT_HOME%
  pause
  exit /b 1
)

where mvn >nul 2>&1
if errorlevel 1 (
  echo [ERROR] Maven not found in PATH.
  pause
  exit /b 1
)

where npm >nul 2>&1
if errorlevel 1 (
  echo [ERROR] npm not found in PATH.
  pause
  exit /b 1
)

where python >nul 2>&1
if errorlevel 1 (
  echo [WARN] python not found in PATH. ai-inference stub may not start.
)

echo [1/8] Starting policy-manager on 8082...
start "policy-manager:8082" cmd /k "cd /d "%PROJECT_HOME%\policy-manager" && mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8082""
timeout /t 2 /nobreak >nul

echo [2/8] Starting blockchain-service on 8083...
start "blockchain-service:8083" cmd /k "cd /d "%PROJECT_HOME%\blockchain-service" && mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8083""
timeout /t 2 /nobreak >nul

echo [3/8] Starting alert-service on 8084...
start "alert-service:8084" cmd /k "cd /d "%PROJECT_HOME%\alert-service" && mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8084""
timeout /t 2 /nobreak >nul

echo [4/8] Starting data-collector on 8085...
start "data-collector:8085" cmd /k "cd /d "%PROJECT_HOME%\data-collector" && mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8085""
timeout /t 2 /nobreak >nul

echo [5/8] Starting attack-automation on 8081...
start "attack-automation:8081" cmd /k "cd /d "%PROJECT_HOME%\attack-automation" && mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081""
timeout /t 2 /nobreak >nul

echo [6/8] Starting api-gateway on 8080...
start "api-gateway:8080" cmd /k "cd /d "%PROJECT_HOME%\api-gateway" && mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8080""
timeout /t 2 /nobreak >nul

echo [7/8] Starting ai-inference stub on 8086...
if exist "%PROJECT_HOME%\scripts\run-ai-stub.bat" (
  start "ai-inference-stub:8086" cmd /k "call "%PROJECT_HOME%\scripts\run-ai-stub.bat""
) else (
  echo [WARN] run-ai-stub.bat not found, skip.
)
timeout /t 2 /nobreak >nul

echo [8/8] Starting frontend on 3000...
if exist "%PROJECT_HOME%\scripts\run-frontend.bat" (
  start "frontend:3000" cmd /k "call "%PROJECT_HOME%\scripts\run-frontend.bat""
) else (
  echo [WARN] run-frontend.bat not found, skip frontend.
)

echo.
echo Start commands sent.
echo Check:
echo   http://localhost:8080/actuator/health
echo   http://localhost:8080/api/v1/dashboard/stats
echo   http://localhost:8086/health
echo   http://localhost:3000
echo.
echo If any port is already in use, close old process and rerun.
pause
endlocal
