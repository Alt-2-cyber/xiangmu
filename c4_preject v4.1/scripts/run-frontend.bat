@echo off
setlocal
cd /d D:\table\c4_preject\frontend
if not exist node_modules npm install
npm run dev
endlocal
