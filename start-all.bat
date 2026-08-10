@echo off
echo ========================================
echo RuoYi-GeoServer 启动脚本
echo ========================================

echo.
echo [1/3] 启动 GeoServer 服务 (端口 8081)...
start "GeoServer" cmd /c "cd /d e:\ai_coding_projects\Ruoyi-geoserver\geoserver-2.22.0\src\web\app && mvn jetty:run -Djetty.port=8081"

timeout /t 30 /nobreak > nul

echo.
echo [2/3] 启动 RuoYi 后端服务 (端口 8080)...
start "RuoYi-Backend" cmd /c "cd /d e:\ai_coding_projects\Ruoyi-geoserver\ruoyi-geoserver && mvn spring-boot:run -pl ruoyi-admin"

timeout /t 20 /nobreak > nul

echo.
echo [3/3] 启动 RuoYi 前端服务 (端口 80)...
start "RuoYi-Frontend" cmd /c "cd /d e:\ai_coding_projects\Ruoyi-geoserver\ruoyi-geoserver\ruoyi-ui && npm run dev"

echo.
echo ========================================
echo 所有服务启动完成！
echo ========================================
echo.
echo 访问地址：
echo - RuoYi 前端: http://localhost:80
echo - RuoYi 后端: http://localhost:8080
echo - GeoServer: http://localhost:8081/geoserver
echo.
pause
