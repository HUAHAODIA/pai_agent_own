@echo off
chcp 65001 >nul
echo ============================================
echo   PaiAgent 本地启动脚本 (Windows)
echo ============================================
echo.

REM ============================================
REM 1. 检查前置条件
REM ============================================
echo [1/6] 检查前置条件...

where java >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] 未找到 Java 21，请先安装 JDK 21 并添加到 PATH
    pause
    exit /b 1
)

where node >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] 未找到 Node.js，请先安装 Node 20+ 并添加到 PATH
    pause
    exit /b 1
)

echo [OK] Java 和 Node.js 已找到

REM ============================================
REM 2. 检查环境变量
REM ============================================
echo.
echo [2/6] 检查环境变量...

if "%DEEPSEEK_API_KEY%"=="sk-placeholder" (
    echo [警告] DEEPSEEK_API_KEY 未设置，LLM 调用将失败
    echo   请运行: set DEEPSEEK_API_KEY=your-api-key-here
) else if "%DEEPSEEK_API_KEY%"=="" (
    echo [警告] DEEPSEEK_API_KEY 未设置，LLM 调用将失败
    echo   请运行: set DEEPSEEK_API_KEY=your-api-key-here
) else (
    echo [OK] DEEPSEEK_API_KEY 已设置
)

if "%ZHIPU_API_KEY%"=="" (
    echo [提示] ZHIPU_API_KEY 未设置（可选，不影响 DeepSeek 模型使用）
) else (
    echo [OK] ZHIPU_API_KEY 已设置
)

REM ============================================
REM 3. 检查 MySQL 连接
REM ============================================
echo.
echo [3/6] 检查 MySQL 连接...

where mysql >nul 2>&1
if %errorlevel% neq 0 (
    echo [警告] 未找到 mysql 客户端，无法自动检查 MySQL 状态
    echo   请确认 MySQL 8.0 已启动，且 localhost:3306 可访问
    goto :check_redis
)

mysql -u pai_agent -ppai_agent123 -h localhost -P 3306 pai_agent -e "SELECT 1" >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] 无法连接 MySQL (pai_agent@localhost:3306/pai_agent)
    echo   请执行以下步骤初始化数据库:
    echo.
    echo   1. 以 root 登录 MySQL:
    echo      mysql -u root -p
    echo.
    echo   2. 执行初始化 SQL:
    echo      CREATE DATABASE pai_agent CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
    echo      CREATE USER 'pai_agent'@'%%' IDENTIFIED BY 'pai_agent123';
    echo      GRANT ALL PRIVILEGES ON pai_agent.* TO 'pai_agent'@'%%';
    echo      FLUSH PRIVILEGES;
    echo.
    pause
    exit /b 1
)

echo [OK] MySQL 连接正常

:check_redis
REM ============================================
REM 4. 检查 Redis 连接
REM ============================================
echo.
echo [4/6] 检查 Redis 连接...

set REDIS_CLI=
if exist "D:\redis\redis-cli.exe" (
    set "REDIS_CLI=D:\redis\redis-cli.exe"
) else (
    where redis-cli >nul 2>&1
    if %errorlevel% neq 0 (
        echo [警告] 未找到 redis-cli，无法自动检查 Redis 状态
        echo   请确认 Redis 已启动，且 localhost:6379 可访问
        goto :start_backend
    )
    set "REDIS_CLI=redis-cli"
)

"%REDIS_CLI%" -h localhost -p 6379 ping >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] 无法连接 Redis (localhost:6379)
    echo   请先启动 Redis 服务:
    echo     start "" "D:\redis\redis-server.exe"
    echo     或以服务方式: net start Redis
    pause
    exit /b 1
)

echo [OK] Redis 连接正常

:start_backend
REM ============================================
REM 5. 启动后端
REM ============================================
echo.
echo [5/6] 启动后端 Spring Boot 应用...

cd /d "%~dp0backend"

if not exist "C:\apache-maven-3.9.6\bin\mvn.cmd" (
    echo [错误] 未找到 Maven (C:\apache-maven-3.9.6\bin\mvn.cmd)
    echo   请先安装 Maven 3.9.6 或修改脚本中的路径
    pause
    exit /b 1
)

echo 正在编译后端项目...
call "C:\apache-maven-3.9.6\bin\mvn.cmd" compile -q
if %errorlevel% neq 0 (
    echo [错误] 后端编译失败
    pause
    exit /b 1
)

echo 正在启动 Spring Boot (端口 8080)...
echo   API 地址: http://localhost:8080/api
echo   按 Ctrl+C 停止后端服务
echo.
start "PaiAgent Backend" cmd /k "C:\apache-maven-3.9.6\bin\mvn.cmd" spring-boot:run -Dspring-boot.run.profiles=local

REM 等待后端启动
echo 等待后端启动 (15秒)...
timeout /t 15 /nobreak >nul

REM ============================================
REM 6. 启动前端
REM ============================================
echo.
echo [6/6] 启动前端 React 应用...

cd /d "%~dp0frontend"

if not exist "node_modules" (
    echo 正在安装前端依赖...
    call npm install
)

echo 正在启动 Vite 开发服务器 (端口 5173)...
echo   访问地址: http://localhost:5173
echo.
start "PaiAgent Frontend" cmd /k npm run dev

echo.
echo ============================================
echo   PaiAgent 已启动!
echo ============================================
echo   前端: http://localhost:5173
echo   后端: http://localhost:8080/api
echo   API 文档: 查看 docs/ 目录
echo.
echo   按任意键退出此窗口（前后端将在独立窗口继续运行）
echo ============================================
pause >nul
