# PaiAgent 项目总结

## 项目概述

**PaiAgent** 是一个面向口腔医学教育（种植科 / Implant Dentistry）的 **AI Agent 工作流平台**。它提供了可视化拖拽式工作流编辑器，支持 AI 大模型调用、工具调用、知识检索增强（RAG）和 Human-in-the-Loop 人工审核，帮助教师构建和运行智能化的临床教学场景。

---

## 技术栈

### 后端
| 技术 | 版本 | 用途 |
|------|------|------|
| Spring Boot | 3.3.6 | 应用框架 |
| Java | 21 | 运行环境 |
| Spring Data JPA | (继承) | ORM / 数据访问 |
| MySQL | 8.0 | 关系数据库 |
| Flyway | 10.x | 数据库迁移 |
| Redis | 3.0+ | 缓存 / LangGraph 状态持久化 |
| Spring AI (OpenAI) | 1.0.0-M5 | AI 模型抽象层 |
| LangGraph4j | 1.8.16 | 工作流状态图引擎 |
| DeepSeek API | deepseek-chat | 主 AI 模型 |
| 智谱 API (Zhipu) | GLM-4 | 辅助 AI 模型 |

### 前端
| 技术 | 版本 | 用途 |
|------|------|------|
| React | 19.2.6 | UI 框架 |
| TypeScript | ~6.0.2 | 类型安全 |
| Vite | 8.0.12 | 构建工具 |
| @xyflow/react | 12.10.2 | 可视化工作流画布 |
| Zustand | 5.0.13 | 状态管理 |
| Axios | 1.16.1 | HTTP 客户端 |

---

## 架构设计

### 三层执行架构

```
┌─────────────────────────────────────────────┐
│  L3: 编排层 (engine/)                        │
│  WorkflowGraphBuilder + ExecutionService     │
│  ──→ 数据库 Workflow → LangGraph4j StateGraph │
│  ──→ 异步执行 + SSE 事件推送                  │
│  ──→ Human-in-the-Loop 暂停/恢复              │
├─────────────────────────────────────────────┤
│  L2: 节点执行层 (node/)                       │
│  NodeAction 接口 + NodeActionRegistry        │
│  ──→ LLMNodeAction (AI 调用)                  │
│  ──→ ToolNodeAction (工具调用)                │
│  ──→ RAGNodeAction (知识检索)                 │
│  ──→ HumanNodeAction (人工交互)               │
├─────────────────────────────────────────────┤
│  L1: 模型层 (config/)                         │
│  SpringAiConfig                              │
│  ──→ DeepSeek ChatModel (api.deepseek.com)   │
│  ──→ Zhipu ChatModel (open.bigmodel.cn)      │
│  ──→ Multi-model routing map                 │
└─────────────────────────────────────────────┘
```

### 执行流程

1. 前端 POST `/api/executions` 发起执行
2. `ExecutionService` 创建 `Execution` 记录
3. `WorkflowGraphBuilder` 将工作流定义转换为 LangGraph4j `StateGraph`
4. `CompiledGraph.stream()` 异步流式执行节点
5. 每完成一个节点，通过 SSE 推送状态更新
6. HUMAN 节点通过 LangGraph4j `interruptBefore` 暂停
7. 前端提交人工输入后，`ExecutionService` 恢复执行

### 数据流

```
前端 (React Flow)
  │
  ▼
Vite Proxy /api → Spring Boot REST API
  │
  ▼
WorkflowService / ExecutionService
  │
  ├──→ JPA Repository → MySQL
  ├──→ Redis (LangGraph checkpoint / cache)
  └──→ Spring AI → DeepSeek / Zhipu API
```

---

## 数据库设计

### ER 概要

```
workflow (1) ──── (N) workflow_node
workflow (1) ──── (N) workflow_edge
workflow (1) ──── (N) execution
execution (1) ──── (N) execution_log
```

### 表结构

**workflow** — 工作流定义
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 主键 |
| name | VARCHAR(200) | 名称 |
| description | TEXT | 描述 |
| is_template | BOOLEAN | 是否模板 |
| template_category | VARCHAR(100) | 模板分类 |
| created_by | VARCHAR(100) | 创建人 |
| is_deleted | BOOLEAN | 软删除标记 |

**workflow_node** — 工作流节点
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 主键 |
| workflow_id | BIGINT FK | 所属工作流 |
| node_key | VARCHAR(100) | 节点标识 |
| node_type | ENUM | LLM / TOOL / RAG / HUMAN / START / END |
| label | VARCHAR(200) | 显示标签 |
| position_x / position_y | DOUBLE | 画布坐标 |
| config_json | JSON | 节点配置 |

**workflow_edge** — 节点连线
| 字段 | 类型 | 说明 |
|------|------|------|
| source_node_key | VARCHAR(100) | 源节点 |
| target_node_key | VARCHAR(100) | 目标节点 |
| data_type | VARCHAR(50) | 传递数据类型 |

**execution** — 执行记录
| 字段 | 类型 | 说明 |
|------|------|------|
| status | ENUM | PENDING / RUNNING / PAUSED / COMPLETED / FAILED / CANCELLED |
| input_variables | JSON | 输入变量 |
| output_variables | JSON | 输出变量 |
| node_states | JSON | 各节点状态快照 |
| thread_id | VARCHAR(100) | LangGraph 线程 ID |

**execution_log** — 执行日志
| 字段 | 类型 | 说明 |
|------|------|------|
| execution_id | BIGINT FK | 所属执行 |
| node_key | VARCHAR(100) | 产生节点 |
| level | VARCHAR(20) | INFO / WARN / ERROR |
| message | TEXT | 日志消息 |
| detail_json | JSON | 详细信息 |

---

## 核心功能

### 1. 可视化工作流编辑器
- React Flow 画布，拖拽创建节点
- 节点连线，定义数据流向
- 节点配置面板（模型选择、Prompt 编写、参数调整）
- 工作流保存 / 复制 / 模板管理

### 2. 多节点类型
| 类型 | 功能 | 配置项 |
|------|------|--------|
| LLM | 调用 AI 大模型 | 模型选择、System Prompt、Temperature、MaxTokens |
| TOOL | 调用内置工具 | 工具选择（评分计算 / 网络搜索）、超时时间 |
| RAG | 知识检索增强生成 | TopK、相似度阈值、知识库查询 |
| HUMAN | 人工输入/审核 | 角色、提示语、审核类型（自由文本 / 批准拒绝） |

### 3. 执行引擎
- 基于 LangGraph4j 的有状态图执行
- 异步执行 + SSE 实时推送日志
- Human-in-the-Loop 暂停恢复
- Redis 持久化检查点
- 跨节点数据引用（如 `parse_case.response`）

### 4. 内置工具
- **评分计算器** — 种植科多维评分（诊断准确性 / 方案合理性 / 规范性），含关键词启发式评分和 A-F 评级
- **网络搜索** — 预留接口

### 5. 预置示例
**种植科病例分析评分** 工作流：
```
学生输入 → AI解析病例 → AI诊断评估 → 评分计算 → 教师审核
(HUMAN)    (LLM)        (LLM)        (TOOL)     (HUMAN)
```

---

## 项目目录结构

```
pai_agent_own/
├── docker-compose.yml              # Docker 部署配置
├── start-local.cmd                 # Windows 一键启动脚本
├── start-local.sh                  # Linux/macOS 一键启动脚本
├── USER_GUIDE.md                   # 用户手册
├── PROJECT_SUMMARY.md              # 本文件
├── pai-agent-workflow-platform.md  # 设计文档（22KB）
│
├── backend/                        # Spring Boot 后端
│   ├── pom.xml                     # Maven 配置
│   └── src/main/
│       ├── java/com/pai/agent/
│       │   ├── PaiAgentApplication.java
│       │   ├── config/             # Spring 配置（CORS、Redis、AI、VectorStore）
│       │   ├── controller/         # REST 控制器
│       │   ├── service/            # 业务逻辑层
│       │   ├── model/
│       │   │   ├── entity/         # JPA 实体
│       │   │   ├── dto/            # 数据传输对象
│       │   │   └── enums/          # 枚举（NodeType, ExecutionStatus）
│       │   ├── repository/         # JPA Repository
│       │   ├── engine/             # LangGraph4j 引擎集成
│       │   │   ├── WorkflowGraphBuilder.java  # StateGraph 构建器
│       │   │   ├── WorkflowState.java         # 状态定义
│       │   │   └── EngineSelector.java        # 引擎选择
│       │   ├── node/               # 节点执行器
│       │   │   ├── NodeAction.java            # 接口
│       │   │   ├── NodeActionRegistry.java    # 注册中心
│       │   │   ├── LLMNodeAction.java         # LLM 节点
│       │   │   ├── ToolNodeAction.java        # 工具节点
│       │   │   ├── RAGNodeAction.java         # RAG 节点
│       │   │   └── HumanNodeAction.java       # 人工节点
│       │   ├── tool/               # 内置工具
│       │   │   └── ScoreCalculatorTool.java
│       │   └── common/exception/   # 异常处理
│       └── resources/
│           ├── application.yml             # 主配置
│           ├── application-local.yml       # 本地开发配置
│           └── db/
│               ├── init-database.sql       # 数据库初始化 SQL
│               └── migration/             # Flyway 迁移
│                   ├── V1__create_workflow_tables.sql
│                   ├── V2__create_execution_tables.sql
│                   └── V3__insert_sample_data.sql
│
└── frontend/                       # React 前端
    ├── package.json
    ├── vite.config.ts              # Vite 配置（含 API 代理）
    └── src/
        ├── main.tsx                # 入口
        ├── App.tsx                 # 根组件
        ├── types/                  # TypeScript 类型定义
        │   ├── workflow.ts
        │   └── execution.ts
        ├── services/               # API 调用层
        │   ├── api.ts              # Axios 实例
        │   ├── workflowApi.ts
        │   └── executionApi.ts
        ├── stores/                 # Zustand 状态管理
        │   ├── workflowStore.ts
        │   └── executionStore.ts
        ├── layouts/                # 布局组件
        │   └── MainLayout.tsx
        └── components/
            ├── Sidebar/            # 左侧节点调色板
            │   └── NodePalette.tsx
            ├── Canvas/             # 中间画布
            │   └── WorkflowCanvas.tsx
            ├── Nodes/              # 自定义节点组件
            │   ├── BaseNode.tsx
            │   └── NodeTypes.ts
            └── Panels/             # 右侧配置 + 顶部工具栏 + 日志面板
                ├── WorkflowPanel.tsx
                ├── NodeConfigPanel.tsx
                └── ExecutionLogPanel.tsx
```

---

## 本地启动摘要

```cmd
# 1. 启动 Redis
"D:\redis\redis-server.exe"

# 2. 初始化数据库（仅首次）
mysql -u root -p < backend\src\main\resources\db\init-database.sql

# 3. 启动后端
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=local

# 4. 启动前端
cd frontend
npm install && npm run dev

# 5. 访问
# http://localhost:5173
```

或使用一键脚本 `start-local.cmd` (Windows) / `start-local.sh` (Unix)。

---

## 配置修复记录

本会话中修复的问题：

| 问题 | 修复 |
|------|------|
| `characterEncoding=utf8mb4` 不被 JDBC 驱动识别 | 改为 `characterEncoding=UTF-8` |
| Redis CLI 不在 PATH（D:\redis） | start-local.cmd 添加 `D:\redis\redis-cli.exe` 自动检测 |
| MySQL root 密码未知 | 通过 user 确认（root / 1234） |
| `pai_agent` 数据库/用户未创建 | 执行 `init-database.sql` 创建 |

---

## 注意事项

1. **API Key** — `DEEPSEEK_API_KEY` 和 `ZHIPU_API_KEY` 需单独配置，否则 LLM 节点调用失败
2. **字符编码** — JDBC URL 中使用 `characterEncoding=UTF-8`，不是 `utf8mb4`
3. **Flyway** — 后端启动时会自动运行数据库迁移，首次启动会创建表结构和示例数据
4. **H2/Human 节点** — 执行到 HUMAN 节点时会暂停，需通过 API 提交人工输入后恢复
5. **Redis 持久化** — Redis 用于 LangGraph4j checkpoint 存储，重启后状态会丢失
6. **前端代理** — Vite 自动代理 `/api` 到 `localhost:8080`，无需额外 CORS 配置
