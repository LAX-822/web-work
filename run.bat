@echo off
chcp 65001 >nul
echo ============================================================
echo   云栖技术博客系统 - 《Web系统开发》课程设计一键启动脚本
echo ============================================================

if exist "C:\Program Files\Microsoft\jdk-21.0.8.9-hotspot\bin\java.exe" (
    set "JAVA_HOME=C:\Program Files\Microsoft\jdk-21.0.8.9-hotspot"
    set "PATH=%JAVA_HOME%\bin;%PATH%"
)

if exist "%LOCALAPPDATA%\Programs\Apache\Maven\apache-maven-3.9.5\bin\mvn.cmd" (
    set "PATH=%LOCALAPPDATA%\Programs\Apache\Maven\apache-maven-3.9.5\bin;%PATH%"
)

echo [INFO] 正在启动 Spring Boot 服务，启动完成后请浏览器访问: http://localhost:8080
echo [INFO] 演示管理员账号: admin / 123456
echo [INFO] 演示创作者账号: linxi / 123456 或 suwan / 123456
echo.

call mvn spring-boot:run
pause
