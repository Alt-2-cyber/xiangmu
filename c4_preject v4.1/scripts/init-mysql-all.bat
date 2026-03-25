@echo off
setlocal
chcp 65001 >nul

set "PROJECT_HOME=D:\table\c4_preject"
set "SQL_FILE=%PROJECT_HOME%\scripts\init-mysql-all.sql"

if "%MYSQL_HOST%"=="" set "MYSQL_HOST=localhost"
if "%MYSQL_PORT%"=="" set "MYSQL_PORT=3306"
if "%MYSQL_USER%"=="" set "MYSQL_USER=root"
if "%MYSQL_PASSWORD%"=="" set "MYSQL_PASSWORD=root"

if not exist "%SQL_FILE%" (
  echo [ERROR] SQL file not found: %SQL_FILE%
  pause
  exit /b 1
)

where mysql >nul 2>&1
if errorlevel 1 (
  echo [ERROR] mysql client not found in PATH.
  echo Please install MySQL client or add it to PATH.
  pause
  exit /b 1
)

echo ========================================
echo OmniTrust MySQL Init Script
echo ========================================
echo host: %MYSQL_HOST%
echo port: %MYSQL_PORT%
echo user: %MYSQL_USER%
echo sql : %SQL_FILE%
echo.

mysql -h %MYSQL_HOST% -P %MYSQL_PORT% -u %MYSQL_USER% -p%MYSQL_PASSWORD% < "%SQL_FILE%"
if errorlevel 1 (
  echo.
  echo [ERROR] MySQL initialization failed.
  echo Tip: set MYSQL_PASSWORD and retry.
  pause
  exit /b 1
)

echo.
echo [OK] MySQL databases/tables initialized successfully.
echo.
echo created dbs: alert_db, attack_db, policy_db
pause
endlocal
