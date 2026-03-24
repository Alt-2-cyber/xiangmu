@echo off
echo ========================================
echo Restart Frontend Development Server
echo ========================================

echo.
echo Stopping existing frontend server...
taskkill /F /IM node.exe /FI "WINDOWTITLE eq *vite*" 2>nul

echo.
echo Starting frontend development server...
cd /d d:\table\c4_preject\frontend
start "Frontend Dev Server" cmd /k "npm run dev"

echo.
echo ========================================
echo Frontend server started!
echo ========================================
echo.
echo Access URL: http://localhost:3000
echo.
pause
