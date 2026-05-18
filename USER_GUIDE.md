# PaiAgent 用户手册

## 1. 项目简介

PaiAgent 是一个面向口腔医学教育（种植科）的 AI Agent 工作流平台。支持拖拽式可视化工作流编辑器，集成了 AI 大模型（DeepSeek / 智谱 GLM）、工具调用、知识检索（RAG）和人工审核（Human-in-the-Loop）等多种节点类型。

核心能力：
- **可视化工作流设计** — 拖拽节点，连线编排，所见即所得
- **多模型支持** — DeepSeek Chat / 智谱 GLM-4 双引擎
- **人工介入** — 学生输入、教师审核节点，支持暂停-恢复执行流程
- **实时日志** — SSE 推送执行状态，逐节点追踪
- **评分工具** — 内置种植科病例评分计算器（多维评估）

---

## 2. 系统要求

| 组件 | 版本要求 |
|------|----------|
| Java | JDK 21+ |
| Node.js | 20+ |
| MySQL | 8.0+ |
| Redis | 7.x（本环境使用 3.0 兼容版） |
| Maven | 3.9+ |

---

## 3. 本地环境安装

### 3.1 MySQL 8.0

1. 安装 MySQL 8.0，记下 root 密码
2. 确保服务已启动，默认端口 `3306`

### 3.2 Redis

1. 安装 Redis（Windows 可下载 [Memurai](https://www.memurai.com/) 或使用 `D:\redis\redis-server.exe`）
2. 默认端口 `6379`，无密码

### 3.3 Java & Node.js

```cmd
# 验证 Java
java -version   # 应该显示 21.x

# 验证 Node.js
node -v         # 应该显示 20.x+
```

### 3.4 Maven

确保 `mvn` 命令可用，或使用项目自带的 `mvnw.cmd` / `mvnw` 脚本。

---

## 4. 环境变量设置

LLM 功能需要设置 API Key（**可选**，不设置则 LLM 节点调用会失败）：

```cmd
# Windows (CMD)
set DEEPSEEK_API_KEY=sk-your-deepseek-api-key
set ZHIPU_API_KEY=your-zhipu-api-key
```

```bash
# Linux/macOS
export DEEPSEEK_API_KEY=sk-your-deepseek-api-key
export ZHIPU_API_KEY=your-zhipu-api-key
```

> 即使不设置 API Key，平台的基本功能（工作流编辑、手动操作等）也能正常使用。

---

## 5. 数据库初始化

首次运行前需要创建数据库和用户。

### 方式一：使用 SQL 脚本（推荐）

以 MySQL root 身份执行预置的初始化脚本：

```cmd
mysql -u root -p < backend\src\main\resources\db\init-database.sql
```

该脚本会：
- 创建 `pai_agent` 数据库（utf8mb4 字符集）
- 创建 `pai_agent` 用户（密码 `pai_agent123`）
- 授予全部权限

### 方式二：手动执行

```sql
CREATE DATABASE pai_agent CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'pai_agent'@'%' IDENTIFIED BY 'pai_agent123';
CREATE USER 'pai_agent'@'localhost' IDENTIFIED BY 'pai_agent123';
GRANT ALL PRIVILEGES ON pai_agent.* TO 'pai_agent'@'%';
GRANT ALL PRIVILEGES ON pai_agent.* TO 'pai_agent'@'localhost';
FLUSH PRIVILEGES;
```

### 验证连接

```cmd
mysql -u pai_agent -ppai_agent123 -h localhost pai_agent -e "SELECT 1"
```

---

## 6. 启动步骤

### 快速启动（一键脚本）

项目根目录提供了启动脚本：

**Windows:**
```cmd
start-local.cmd
```

**Linux/macOS:**
```bash
chmod +x start-local.sh
./start-local.sh
```

脚本会自动执行：
1. 检查 Java / Node.js 环境
2. 检查环境变量（DEEPSEEK_API_KEY, ZHIPU_API_KEY）
3. 检查 MySQL 连接
4. 检查 Redis 连接
5. 编译并启动后端（端口 8080）
6. 安装前端依赖并启动开发服务器（端口 5173）

### 手动启动（分步）

#### 步骤 1：启动 Redis

```cmd
# Windows
"D:\redis\redis-server.exe"
```

验证：
```cmd
redis-cli ping
# 应返回: PONG
```

#### 步骤 2：启动后端

```cmd
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

后端启动后，Flyway 会自动执行数据库迁移脚本：
- V1：创建 workfow 定义表
- V2：创建执行记录表
- V3：插入示例数据（种植科病例分析评分工作流）

启动成功后日志显示：
```
Started PaiAgentApplication in X.XXX seconds
Tomcat started on port 8080 (http)
```

#### 步骤 3：启动前端

```cmd
cd frontend
npm install    # 首次运行需要
npm run dev
```

启动成功后显示：
```
VITE v8.0.13  ready in XXX ms
➜  Local:   http://localhost:5173/
```

---

## 7. 访问方式

浏览器打开 **http://localhost:5173** 即可进入工作流平台。

### 端口配置一览

| 服务 | 端口 | 说明 |
|------|------|------|
| 前端 (Vite) | 5173 | 用户访问入口 |
| 后端 (Spring Boot) | 8080 | REST API 服务 |
| MySQL | 3306 | 数据库 |
| Redis | 6379 | 缓存/状态存储 |

### 前端代理配置

Vite 开发服务器自动将 `/api` 请求代理到后端 `http://localhost:8080`。无需配置 CORS。

### API 端点

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/workflows` | 获取工作流列表 |
| GET | `/api/workflows/templates` | 获取模板列表 |
| GET | `/api/workflows/{id}` | 获取工作流详情 |
| POST | `/api/workflows` | 创建工作流 |
| PUT | `/api/workflows/{id}` | 更新工作流 |
| DELETE | `/api/workflows/{id}` | 删除工作流（软删除） |
| POST | `/api/workflows/{id}/duplicate` | 复制工作流 |
| POST | `/api/executions` | 启动执行 |
| GET | `/api/executions/{id}` | 获取执行状态 |
| POST | `/api/executions/{id}/human-input` | 提交人工输入 |
| POST | `/api/executions/{id}/stop` | 停止执行 |
| GET | `/api/executions/{id}/events` | SSE 实时日志流 |
| GET | `/api/executions/{id}/logs` | 获取执行日志列表 |
| GET | `/api/nodes/types` | 获取可用节点类型 |
| GET | `/api/nodes/tools` | 获取可用工具列表 |

---

## 8. 配置文件说明

### 后端配置

主配置文件：`backend/src/main/resources/application.yml`
本地覆盖配置：`backend/src/main/resources/application-local.yml`

关键配置项：

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/pai_agent?useUnicode=true&characterEncoding=UTF-8&...
    username: pai_agent
    password: pai_agent123

  flyway:
    enabled: true
    locations: classpath:db/migration

  data:
    redis:
      host: localhost
      port: 6379

pai:
  ai:
    providers:
      deepseek:
        api-key: ${DEEPSEEK_API_KEY:sk-placeholder}
        model: deepseek-chat
      zhipu:
        api-key: ${ZHIPU_API_KEY:sk-placeholder}
        model: glm-4
```

### 前端配置

代理配置在 `frontend/vite.config.ts`：

```ts
server: {
  port: 5173,
  proxy: {
    '/api': {
      target: 'http://localhost:8080',
      changeOrigin: true
    }
  }
}
```

---

## 9. 使用指南

### 工作流编辑器

1. 打开 http://localhost:5173
2. 左侧 **节点面板** 显示 4 种可用节点类型：
   - **LLM**（蓝色）— AI 大模型调用
   - **TOOL**（琥珀色）— 工具调用（评分计算等）
   - **RAG**（绿色）— 知识检索增强
   - **HUMAN**（紫色）— 人工输入/审核
3. 将节点拖拽到画布中
4. 用连线连接节点（从左端拖到右端）
5. 点击节点，右侧面板显示配置项

### 运行工作流

1. 保存工作流后，点击顶部工具栏的 **运行** 按钮
2. 执行日志面板会实时显示每个节点的执行状态
3. HUMAN 节点会暂停执行，等待用户输入
4. 输入提交后，工作流继续执行

### 预置模板

系统预置了 **种植科病例分析评分** 工作流模板：

- 学生输入病例信息 → AI 解析病例要点 → AI 诊断评估 → 评分计算（多维评分）→ 教师审核

---

## 10. 常见问题

### Q: 后端启动失败，报 `Access denied for user 'pai_agent'`

需要先执行数据库初始化脚本（见第 5 节），创建 `pai_agent` 数据库和用户。

### Q: 后端启动失败，报 `Unsupported character encoding 'utf8mb4'`

检查 `application.yml` 中的 JDBC URL，确保 `characterEncoding=UTF-8`（已修复）。

### Q: 前端无法连接后端 API

确认后端已启动在 `http://localhost:8080`，且前端 Vite 代理配置正确。

### Q: LLM 调用失败

检查环境变量 `DEEPSEEK_API_KEY` 是否已正确设置。

### Q: Redis 连接失败

确认 Redis 服务已启动：
```cmd
redis-cli ping
```

### Q: 端口被占用

使用以下命令查看端口占用并释放：
```cmd
netstat -ano | findstr :8080
netstat -ano | findstr :5173
```

---

## 11. 停止服务

```cmd
# 停止前端: Ctrl+C 在前端终端窗口
# 停止后端: Ctrl+C 在后端终端窗口
# 停止 Redis:
redis-cli shutdown
```

---

## 12. 数据库表结构

| 表名 | 说明 |
|------|------|
| `workflow` | 工作流定义 |
| `workflow_node` | 工作流节点 |
| `workflow_edge` | 节点连线 |
| `execution` | 执行记录 |
| `execution_log` | 执行日志 |
| `flyway_schema_history` | Flyway 迁移历史 |
