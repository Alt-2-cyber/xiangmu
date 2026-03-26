@echo off
setlocal

echo ========================================
echo OmniTrust one-click stop
echo ========================================

echo [1/2] Killing known service ports...
for %%P in (3000 8080 8081 8082 8083 8084 8085 8086) do (
  for /f "tokens=5" %%A in ('netstat -aon ^| findstr :%%P ^| findstr LISTENING') do (
    echo - kill PID %%A on port %%P
    taskkill /PID %%A /F >nul 2>&1
  )
)

echo [2/2] Killing common java/python/node leftovers...
for %%N in (java.exe python.exe node.exe) do (
  taskkill /IM %%N /F >nul 2>&1
)

echo.
echo [OK] Stop commands sent.
echo If any window still exists, close it manually.
pause
endlocal
