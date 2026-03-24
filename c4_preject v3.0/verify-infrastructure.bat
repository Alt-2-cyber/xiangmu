@echo off
chcp 65001 >nul
echo ========================================
echo Verifying Infrastructure Services
echo ========================================

echo.
echo [1/3] Checking Memurai (Redis)...
"C:\Program Files\Memurai\memurai-cli.exe" ping
if %errorlevel% equ 0 (
    echo [OK] Memurai is running
) else (
    echo [ERROR] Memurai is not running
)

echo.
echo [2/3] Checking Kafka...
netstat -ano | findstr ":9092" >nul
if %errorlevel% equ 0 (
    echo [OK] Kafka is running on port 9092
) else (
    echo [ERROR] Kafka is not running
)

echo.
echo [3/3] Checking Alert Service...
netstat -ano | findstr ":8084" >nul
if %errorlevel% equ 0 (
    echo [OK] Alert Service is running on port 8084
) else (
    echo [ERROR] Alert Service is not running
)

echo.
echo ========================================
echo Verification complete!
echo ========================================
echo.
echo Note: Kafka 4.x does not use Zookeeper
echo.
pause
