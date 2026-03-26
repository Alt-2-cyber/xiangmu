@echo off
setlocal
cd /d D:\table\c4_preject\ai-inference\python
if not exist .venv\Scripts\python.exe python -m venv .venv
.venv\Scripts\python -m pip install -q -r requirements-minimal.txt
.venv\Scripts\python app_stub.py
endlocal
