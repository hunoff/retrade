@echo off
REM 闲转(Retrade) 本地开发环境启动 —— Docker 方案
REM 前提：Docker Desktop (WSL2) 已安装并在运行
REM 说明：Redis/MinIO/RabbitMQ 起容器；MySQL 用你本机原生实例(3306)
cd /d %~dp0

echo.
echo ============================================
echo   闲转 Retrade 本地中间件 (Docker)
echo   Redis / MinIO / RabbitMQ 容器化启动
echo   MySQL 8 使用本机原生实例 (localhost:3306)
echo ============================================
echo.

docker compose -f docker-compose.dev.yml up -d

echo.
echo 启动完成，验证方式：
echo   Redis    : docker exec retrade-redis redis-cli ping  (应返回 PONG)
echo   MinIO    : 浏览器打开 http://localhost:9001   账号 retrade / retrade123
echo   RabbitMQ : 浏览器打开 http://localhost:15672  guest / guest
echo   MySQL    : 确认你本机 MySQL 在 3306 监听且 retrade 库已建
echo.
echo 停止全部： docker compose -f docker-compose.dev.yml down
echo.
pause
