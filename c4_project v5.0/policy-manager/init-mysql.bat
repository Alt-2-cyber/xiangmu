@echo off
echo ========================================
echo Policy Manager MySQL 初始化
echo ========================================
echo.

echo 创建数据库...
mysql -u root -proot -e "CREATE DATABASE IF NOT EXISTS policy_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

echo.
echo 初始化表结构...
mysql -u root -proot policy_db < src\main\resources\db\init-mysql.sql

echo.
echo ========================================
echo 初始化完成！
echo ========================================
echo.
echo 数据库信息:
echo   主机: localhost
echo   端口: 3306
echo   数据库: policy_db
echo   用户名: root
echo   密码: root
echo.
pause
