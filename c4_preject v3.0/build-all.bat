@echo off
echo ========================================
echo OmniTrust Full Build Script
echo ========================================

set PROJECT_HOME=d:\table\c4_preject

echo.
echo [1/2] Building all backend services...
echo This may take several minutes...
echo.

cd /d %PROJECT_HOME%
call mvn clean install -DskipTests

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo Backend build failed!
    pause
    exit /b 1
)

echo.
echo Backend build completed successfully!
echo.

echo [2/2] Building frontend...
cd /d %PROJECT_HOME%\frontend
call npm run build

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo Frontend build failed!
    pause
    exit /b 1
)

echo.
echo ========================================
echo All builds completed successfully!
echo ========================================
echo.
echo JAR files created:
dir /b %PROJECT_HOME%\api-gateway\target\*.jar 2>nul
dir /b %PROJECT_HOME%\policy-manager\target\*.jar 2>nul
dir /b %PROJECT_HOME%\data-collector\target\*.jar 2>nul
dir /b %PROJECT_HOME%\blockchain-service\target\*.jar 2>nul
dir /b %PROJECT_HOME%\alert-service\target\*.jar 2>nul
dir /b %PROJECT_HOME%\attack-automation\target\*.jar 2>nul
echo.
echo Frontend dist created at: %PROJECT_HOME%\frontend\dist
echo.
pause
