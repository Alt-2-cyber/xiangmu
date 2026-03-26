@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion

echo ========================================
echo OmniTrust Full Build Script (Win11)
echo ========================================

set "PROJECT_HOME=D:\table\c4_preject"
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
  echo [WARN] npm not found in PATH. Frontend build will be skipped.
  set "SKIP_FRONTEND=1"
) else (
  set "SKIP_FRONTEND=0"
)

echo.
echo [1/3] Building backend parent and modules...
echo.
cd /d "%PROJECT_HOME%"
call mvn -T 1C clean install -DskipTests
if errorlevel 1 (
  echo.
  echo [ERROR] Backend build failed.
  echo Tip: run 'mvn -e -DskipTests install' in failed module for details.
  pause
  exit /b 1
)

echo.
echo [2/3] Verifying key backend modules jars...
set "JAR_FAIL=0"

call :check_jar "api-gateway" "api-gateway"
call :check_jar "policy-manager" "policy-manager"
call :check_jar "data-collector" "data-collector"
call :check_jar "blockchain-service" "blockchain-service"
call :check_jar "alert-service" "alert-service"
call :check_jar "attack-automation" "attack-automation"

if "%JAR_FAIL%"=="1" (
  echo.
  echo [ERROR] One or more backend jars are missing.
  pause
  exit /b 1
)

if "%SKIP_FRONTEND%"=="1" (
  echo.
  echo [3/3] Frontend build skipped (npm not found).
  goto :summary
)

echo.
echo [3/3] Building frontend...
cd /d "%PROJECT_HOME%\frontend"
if not exist "node_modules" (
  echo [INFO] node_modules not found, installing dependencies...
  call npm install
  if errorlevel 1 (
    echo.
    echo [ERROR] Frontend dependency install failed.
    pause
    exit /b 1
  )
)

call npm run build
if errorlevel 1 (
  echo.
  echo [ERROR] Frontend build failed.
  pause
  exit /b 1
)

:summary
echo.
echo ========================================
echo All builds completed successfully!
echo ========================================
echo.
echo Backend jars:
dir /b "%PROJECT_HOME%\api-gateway\target\*.jar" 2>nul
dir /b "%PROJECT_HOME%\policy-manager\target\*.jar" 2>nul
dir /b "%PROJECT_HOME%\data-collector\target\*.jar" 2>nul
dir /b "%PROJECT_HOME%\blockchain-service\target\*.jar" 2>nul
dir /b "%PROJECT_HOME%\alert-service\target\*.jar" 2>nul
dir /b "%PROJECT_HOME%\attack-automation\target\*.jar" 2>nul

echo.
if "%SKIP_FRONTEND%"=="0" (
  echo Frontend dist: %PROJECT_HOME%\frontend\dist
) else (
  echo Frontend dist: skipped
)

echo.
pause
exit /b 0

:check_jar
set "MODULE=%~1"
set "DIR=%~2"
dir /b "%PROJECT_HOME%\%DIR%\target\*.jar" >nul 2>&1
if errorlevel 1 (
  echo [FAIL] %MODULE% jar not found.
  set "JAR_FAIL=1"
) else (
  echo [ OK ] %MODULE% jar found.
)
exit /b 0
