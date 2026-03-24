@echo off
chcp 65001 >nul
echo ========================================
echo Downloading Kafka Binary Version
echo ========================================
echo.
echo Current Kafka installation is SOURCE CODE version.
echo Need to download BINARY version.
echo.
echo Please download from:
echo https://kafka.apache.org/downloads
echo.
echo Select: Scala 2.13 - kafka_2.13-3.6.1.tgz (or latest)
echo.
echo After download:
echo 1. Extract to C:\Kafka (replace current source code)
echo 2. Run: start-infrastructure.bat
echo.
pause
