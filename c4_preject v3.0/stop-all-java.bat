@echo off
echo ========================================
echo Stopping all Java processes
echo ========================================

echo Stopping all Java services...
taskkill /F /IM java.exe 2>nul

if %ERRORLEVEL% EQU 0 (
    echo All Java processes stopped successfully.
) else (
    echo No Java processes found or already stopped.
)

echo.
echo ========================================
echo Done
echo ========================================
pause
