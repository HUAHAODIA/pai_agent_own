#!/bin/bash
# PaiAgent 本地启动脚本 (Linux/macOS)
set -e

echo "============================================"
echo "  PaiAgent 本地启动脚本"
echo "============================================"
echo ""

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# ============================================
# 1. 检查前置条件
# ============================================
echo "[1/6] 检查前置条件..."

if ! command -v java &> /dev/null; then
    echo "[错误] 未找到 Java 21，请先安装 JDK 21"
    exit 1
fi

if ! command -v node &> /dev/null; then
    echo "[错误] 未找到 Node.js，请先安装 Node 20+"
    exit 1
fi

echo "[OK] Java 和 Node.js 已找到"

# ============================================
# 2. 检查环境变量
# ============================================
echo ""
echo "[2/6] 检查环境变量..."

if [ -z "$DEEPSEEK_API_KEY" ] || [ "$DEEPSEEK_API_KEY" = "sk-placeholder" ]; then
    echo "[警告] DEEPSEEK_API_KEY 未设置，LLM 调用将失败"
    echo "  请运行: export DEEPSEEK_API_KEY=your-api-key-here"
else
    echo "[OK] DEEPSEEK_API_KEY 已设置"
fi

if [ -z "$ZHIPU_API_KEY" ]; then
    echo "[提示] ZHIPU_API_KEY 未设置（可选）"
else
    echo "[OK] ZHIPU_API_KEY 已设置"
fi

# ============================================
# 3. 检查 MySQL
# ============================================
echo ""
echo "[3/6] 检查 MySQL 连接..."

if command -v mysql &> /dev/null; then
    if mysql -u pai_agent -ppai_agent123 -h localhost -P 3306 pai_agent -e "SELECT 1" &> /dev/null; then
        echo "[OK] MySQL 连接正常"
    else
        echo "[错误] 无法连接 MySQL"
        echo "  请执行初始化 SQL:"
        echo "  mysql -u root -p -e \"CREATE DATABASE pai_agent CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; CREATE USER 'pai_agent'@'%' IDENTIFIED BY 'pai_agent123'; GRANT ALL PRIVILEGES ON pai_agent.* TO 'pai_agent'@'%'; FLUSH PRIVILEGES;\""
        exit 1
    fi
else
    echo "[警告] 未找到 mysql 客户端，请确认 MySQL 已启动"
fi

# ============================================
# 4. 检查 Redis
# ============================================
echo ""
echo "[4/6] 检查 Redis 连接..."

if command -v redis-cli &> /dev/null; then
    if redis-cli -h localhost -p 6379 ping &> /dev/null; then
        echo "[OK] Redis 连接正常"
    else
        echo "[错误] 无法连接 Redis (localhost:6379)"
        echo "  请先启动 Redis: redis-server"
        exit 1
    fi
else
    echo "[警告] 未找到 redis-cli，请确认 Redis 已启动"
fi

# ============================================
# 5. 启动后端
# ============================================
echo ""
echo "[5/6] 启动后端 Spring Boot 应用..."

cd "$SCRIPT_DIR/backend"

echo "正在编译后端项目..."
./mvnw compile -q 2>/dev/null || mvn compile -q

echo "正在启动 Spring Boot (端口 8080)..."
echo "  API 地址: http://localhost:8080/api"
mvn spring-boot:run -Dspring-boot.run.profiles=local &
BACKEND_PID=$!

echo "等待后端启动 (15秒)..."
sleep 15

# ============================================
# 6. 启动前端
# ============================================
echo ""
echo "[6/6] 启动前端 React 应用..."

cd "$SCRIPT_DIR/frontend"

if [ ! -d "node_modules" ]; then
    echo "正在安装前端依赖..."
    npm install
fi

echo "正在启动 Vite 开发服务器 (端口 5173)..."
echo "  访问地址: http://localhost:5173"
npm run dev &
FRONTEND_PID=$!

echo ""
echo "============================================"
echo "  PaiAgent 已启动!"
echo "============================================"
echo "  前端: http://localhost:5173"
echo "  后端: http://localhost:8080/api"
echo ""
echo "  后端 PID: $BACKEND_PID"
echo "  前端 PID: $FRONTEND_PID"
echo "  按 Ctrl+C 停止所有服务"
echo "============================================"

trap "kill $BACKEND_PID $FRONTEND_PID 2>/dev/null; exit" INT TERM
wait
