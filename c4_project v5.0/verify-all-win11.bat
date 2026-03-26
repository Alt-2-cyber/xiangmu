@echo off
setlocal
chcp 65001 >nul

echo ========================================
echo OmniTrust quick verify

echo ========================================

set PASS=1

call :check_http "gateway" "http://localhost:8080/actuator/health"
call :check_http "policy-manager" "http://localhost:8082/actuator/health"
call :check_http "blockchain-service" "http://localhost:8083/actuator/health"
call :check_http "alert-service" "http://localhost:8084/actuator/health"
call :check_http "attack-automation" "http://localhost:8081/actuator/health"
call :check_http "ai-stub" "http://localhost:8086/health"
call :check_http "frontend" "http://localhost:3000"

echo.
if "%PASS%"=="1" (
  echo [OK] All checks passed.
) else (
  echo [WARN] Some checks failed.
)

echo.
pause
exit /b 0

:check_http
set NAME=%~1
set URL=%~2
curl -s -m 5 %URL% >nul 2>&1
if errorlevel 1 (
  echo [FAIL] %NAME% - %URL%
  set PASS=0
) else (
  echo [ OK ] %NAME% - %URL%
)
exit /b 0
