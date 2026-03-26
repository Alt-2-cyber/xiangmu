@echo off
echo ============================================================
echo OmniTrust API Gateway 测试脚本
echo ============================================================
echo.

echo [1] 健康检查
echo ------------------------------------------------------------
curl -s http://localhost:8080/actuator/health
echo.
echo.

echo [2] 生成 JWT Token
echo ------------------------------------------------------------
python generate_jwt.py
echo.

echo [3] 测试路由（需要先启动后端服务）
echo ------------------------------------------------------------
echo 测试 Policy Manager 路由:
curl -s http://localhost:8080/api/v1/policies
echo.
echo.

echo 测试完成！
pause
