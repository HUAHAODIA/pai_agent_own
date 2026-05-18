# PaiAgent 工作流平台实现计划

## Context

构建面向种植科医学生教学场景的 AI Agent 工作流平台（PaiAgent），核心功能是可视化拖拽式工作流编辑器 + 后端工作流引擎。用户自由组合 LLM/Tool/RAG/Human 节点，构建教学评估、病例分析等工作流。**开发策略：后端优先**，先把引擎和 API 做通（含示例数据），前端简单调用验证。

**关键技术决策**：使用 **LangGraph4j Core + LangGraph4j Spring AI** 作为工作流编排引擎，替代自研 GraphRunner。LangGraph4j 提供开箱即用的 StateGraph、条件边、Checkpointing、Human-in-the-Loop 支持。

## 技术栈

| 层级 | 技术 | 说明 |
|------|------|------|
| 前端 | React 18 + TS + Vite 5 + React Flow v12 + Zustand | 工作流可视化编辑器 |
| 后端 | Spring Boot 3.3 + Java 21 | 主框架 |
| AI 框架 | Spring AI 1.0+ | 模型调用抽象层 |
| 工作流引擎 | **LangGraph4j Core 1.8.16** + **LangGraph4j Spring AI 1.8.16** | StateGraph + 节点编排 |
| 检查点 | **LangGraph4j Redis Saver** | Redis 状态持久化 |
| 大模型 | DeepSeek + 智谱AI (OpenAI 兼容接口) | 通过 Spring AI OpenAI starter 接入 |
| 数据库 | MySQL 8 + Redis 7 | 关系存储 + 缓存/检查点 |
| 实时通信 | SSE (SseEmitter) | 执行事件推送 |
| 数据库迁移 | Flyway | 版本化 DDL |
| 部署 | Docker Compose | 一键启动 |

## Maven 核心依赖

```xml
<!-- LangGraph4j -->
<dependency>
    <groupId>org.bsc.langgraph4j</groupId>
    <artifactId>langgraph4j-core</artifactId>
    <version>1.8.16</version>
</dependency>
<dependency>
    <groupId>org.bsc.langgraph4j</groupId>
    <artifactId>langgraph4j-spring-ai</artifactId>
    <version>1.8.16</version>
</dependency>
<dependency>
    <groupId>org.bsc.langgraph4j</groupId>
    <artifactId>langgraph4j-redis-saver</artifactId>
    <version>1.8.16</version>
</dependency>

<!-- Spring AI (OpenAI 兼容，覆盖 DeepSeek/智谱) -->
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-openai-spring-boot-starter</artifactId>
</dependency>

<!-- Spring Boot -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>
```

## 项目结构

```
d:/pai_agent_own/
├── docker-compose.yml                        # MySQL 8 + Redis 7
├── .gitignore
│
├── backend/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/pai/agent/
│       │   ├── PaiAgentApplication.java
│       │   │
│       │   ├── config/
│       │   │   ├── SpringAiConfig.java        # DeepSeek/智谱 ChatModel Bean
│       │   │   ├── RedisConfig.java
│       │   │   └── CorsConfig.java
│       │   │
│       │   ├── controller/
│       │   │   ├── WorkflowController.java     # 工作流 CRUD
│       │   │   ├── ExecutionController.java    # 执行控制 + SSE
│       │   │   └── NodeRegistryController.java # 节点类型查询
│       │   │
│       │   ├── model/
│       │   │   ├── entity/
│       │   │   │   ├── Workflow.java
│       │   │   │   ├── WorkflowNode.java
│       │   │   │   ├── WorkflowEdge.java
│       │   │   │   ├── Execution.java
│       │   │   │   └── ExecutionLog.java
│       │   │   ├── dto/
│       │   │   │   ├── WorkflowDto.java
│       │   │   │   ├── NodeDto.java
│       │   │   │   ├── ExecutionRequest.java
│       │   │   │   └── ExecutionResponse.java
│       │   │   └── enums/
│       │   │       ├── NodeType.java           # LLM, TOOL, RAG, HUMAN, START, END
│       │   │       └── ExecutionStatus.java    # PENDING, RUNNING, PAUSED, COMPLETED, FAILED
│       │   │
│       │   ├── repository/
│       │   │   ├── WorkflowRepository.java
│       │   │   ├── WorkflowNodeRepository.java
│       │   │   ├── WorkflowEdgeRepository.java
│       │   │   ├── ExecutionRepository.java
│       │   │   └── ExecutionLogRepository.java
│       │   │
│       │   ├── service/
│       │   │   ├── WorkflowService.java        # 工作流 CRUD 业务逻辑
│       │   │   ├── ExecutionService.java       # 执行编排 (调用 GraphBuilder)
│       │   │   └── NodeRegistryService.java    # 节点类型注册表
│       │   │
│       │   ├── engine/                         # L3 编排层 (LangGraph4j)
│       │   │   ├── WorkflowGraphBuilder.java   # 核心: DB模型 → LangGraph4j StateGraph
│       │   │   ├── WorkflowState.java          # 图执行状态定义 (AgentState)
│       │   │   └── EngineSelector.java         # 引擎选择器 (预留)
│       │   │
│       │   ├── node/                           # L2 节点执行层 (NodeAction 实现)
│       │   │   ├── LLMNodeAction.java          # 实现 NodeAction<WorkflowState>
│       │   │   ├── ToolNodeAction.java         # 实现 NodeAction<WorkflowState>
│       │   │   ├── RAGNodeAction.java          # 实现 NodeAction<WorkflowState>
│       │   │   ├── HumanNodeAction.java        # 实现 NodeAction<WorkflowState>
│       │   │   └── NodeActionRegistry.java     # 节点动作注册表
│       │   │
│       │   ├── tool/                           # 工具节点具体实现
│       │   │   ├── ScoreCalculatorTool.java    # 种植科评分工具
│       │   │   └── WebSearchTool.java          # 搜索工具 (预留)
│       │   │
│       │   └── common/
│       │       └── exception/
│       │           └── GlobalExceptionHandler.java
│       │
│       └── resources/
│           ├── application.yml
│           ├── application-dev.yml
│           └── db/migration/
│               ├── V1__create_workflow_tables.sql
│               └── V2__create_execution_tables.sql
│
└── frontend/
    ├── package.json
    ├── vite.config.ts
    ├── index.html
    └── src/
        ├── main.tsx
        ├── App.tsx
        ├── layouts/MainLayout.tsx
        ├── components/
        │   ├── Sidebar/NodePalette.tsx
        │   ├── Canvas/WorkflowCanvas.tsx
        │   ├── Nodes/
        │   │   ├── BaseNode.tsx
        │   │   ├── LLMNode.tsx
        │   │   ├── ToolNode.tsx
        │   │   ├── RAGNode.tsx
        │   │   └── HumanNode.tsx
        │   └── Panels/
        │       ├── NodeConfigPanel.tsx
        │       ├── WorkflowPanel.tsx
        │       └── ExecutionLogPanel.tsx
        ├── stores/
        │   ├── workflowStore.ts
        │   └── executionStore.ts
        ├── services/
        │   ├── api.ts
        │   ├── workflowApi.ts
        │   └── executionApi.ts
        ├── types/
        │   ├── workflow.ts
        │   └── execution.ts
        └── utils/
            └── nodeFactory.ts
```

## 核心架构设计

### L1 模型调用层 — Spring AI 多模型配置

DeepSeek 和智谱 AI 均使用 OpenAI 兼容接口，通过 `spring-ai-openai-spring-boot-starter` 接入，配置不同 base-url：

```yaml
# application.yml
spring:
  ai:
    openai:
      api-key: ${DEEPSEEK_API_KEY}
      base-url: https://api.deepseek.com
      chat:
        options:
          model: deepseek-chat
          temperature: 0.7

# 智谱AI 通过自定义 Bean 配置 (OpenAI 兼容)
pai:
  ai:
    providers:
      deepseek:
        api-key: ${DEEPSEEK_API_KEY}
        base-url: https://api.deepseek.com
        model: deepseek-chat
      zhipu:
        api-key: ${ZHIPU_API_KEY}
        base-url: https://open.bigmodel.cn/api/paas/v4
        model: glm-4
```

`SpringAiConfig.java` 创建多个 `ChatModel` Bean，按 provider 名称区分。

### L2 节点执行层 — LangGraph4j NodeAction

每种节点类型实现 `NodeAction<WorkflowState>` 接口：

```java
// 节点动作接口 (LangGraph4j)
public interface NodeAction<S> {
    Map<String, Object> apply(S state);
}

// LLM 节点示例
@Component
public class LLMNodeAction implements NodeAction<WorkflowState> {
    @Override
    public Map<String, Object> apply(WorkflowState state) {
        String nodeId = state.getCurrentNodeId();
        LLMConfig config = state.getNodeConfig(nodeId, LLMConfig.class);
        ChatModel chatModel = modelRouter.getChatModel(config.getModel());
        // 构建提示词，调用模型，返回结果
        String response = chatModel.call(prompt);
        return Map.of("response", response, "usage", usage);
    }
}
```

| 节点类型 | NodeAction 实现 | 关键行为 |
|----------|-----------------|----------|
| LLM | `LLMNodeAction` | 读取模型配置 → 调用 ChatModel → 返回 response |
| Tool | `ToolNodeAction` | 读取工具ID → 查找 ToolFunction → 执行 → 返回 result |
| RAG | `RAGNodeAction` | 读取知识库配置 → 向量检索 → 增强 Prompt → 调用 ChatModel |
| Human | `HumanNodeAction` | 返回等待状态，由 LangGraph4j interrupt 机制处理 |

### L3 编排层 — LangGraph4j StateGraph (核心)

**WorkflowGraphBuilder** 是核心类，负责将数据库中的工作流定义转换为 LangGraph4j 的 `StateGraph`：

```java
@Component
public class WorkflowGraphBuilder {

    public CompiledGraph<WorkflowState> buildGraph(Workflow workflow) {
        // 1. 定义 StateGraph
        StateGraph<WorkflowState> graph = new StateGraph<>(
            WorkflowState.class, WorkflowState::new
        );

        // 2. 添加节点
        for (WorkflowNode node : workflow.getNodes()) {
            NodeAction<WorkflowState> action = registry.getAction(node.getNodeType());
            graph.addNode(node.getNodeKey(), (state) -> action.apply(state));
        }

        // 3. 添加边
        for (WorkflowEdge edge : workflow.getEdges()) {
            graph.addEdge(edge.getSourceNodeKey(), edge.getTargetNodeKey());
        }

        // 4. 设置入口和终点
        graph.setEntryPoint(startNodeKey);
        graph.addEdge(lastNodeKey, END);

        // 5. 编译 (含 Redis CheckpointSaver)
        return graph.compile(
            CompileConfig.builder()
                .checkpointSaver(redisSaver)
                .build()
        );
    }
}
```

**WorkflowState** 定义（图执行时的状态对象）：

```java
public class WorkflowState extends AgentState {
    // 继承 LangGraph4j AgentState
    // 包含: 当前节点ID、各节点输出、输入变量、执行日志等
    // 通过 Map<String, Object> 存储异构数据
}
```

**Human-in-the-Loop** — 使用 LangGraph4j 的 interrupt 机制：

```java
// 编译时配置中断点
graph.compile(
    CompileConfig.builder()
        .checkpointSaver(redisSaver)
        .interruptBefore(List.of("human_review_node"))  // 人工节点前中断
        .build()
);

// 恢复执行 (收到人工输入后)
compiledGraph.stream(null, RunnableConfig.builder()
    .threadId(executionId)
    .build()
);
```

### 执行流程

```
前端 POST /api/executions
    ↓
ExecutionService.start(workflowId, inputVars)
    ↓
WorkflowGraphBuilder.buildGraph(workflow) → CompiledGraph
    ↓
compiledGraph.stream(initialState) → 逐节点执行
    ↓ 每个节点完成
SSE 事件推送 → 前端实时更新
    ↓ 遇到 Human 节点
interrupt → 等待前端 POST /api/executions/{id}/human-input
    ↓
updateState + resume → 继续执行
    ↓ 全部完成
Execution 状态 → COMPLETED
```

### 数据库设计 (MySQL)

**V1__create_workflow_tables.sql**:

```sql
CREATE TABLE workflow (
    id BIGINT PK AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    is_template BOOLEAN DEFAULT FALSE,
    template_category VARCHAR(100),  -- case_analysis, scoring, surgical_plan
    created_by BIGINT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted BOOLEAN DEFAULT FALSE
);

CREATE TABLE workflow_node (
    id BIGINT PK AUTO_INCREMENT,
    workflow_id BIGINT NOT NULL FK → workflow.id (CASCADE),
    node_key VARCHAR(100) NOT NULL,  -- 图内稳定标识，如 "node_1"
    node_type VARCHAR(50) NOT NULL,  -- LLM, TOOL, RAG, HUMAN, START, END
    label VARCHAR(255) NOT NULL,
    position_x DOUBLE NOT NULL,
    position_y DOUBLE NOT NULL,
    config_json JSON NOT NULL,       -- 节点类型特定配置
    UNIQUE KEY uk_node_key (workflow_id, node_key)
);

CREATE TABLE workflow_edge (
    id BIGINT PK AUTO_INCREMENT,
    workflow_id BIGINT NOT NULL FK → workflow.id (CASCADE),
    source_node_key VARCHAR(100) NOT NULL,
    target_node_key VARCHAR(100) NOT NULL,
    source_handle VARCHAR(100),
    target_handle VARCHAR(100),
    data_type VARCHAR(50) DEFAULT 'text'
);
```

**V2__create_execution_tables.sql**:

```sql
CREATE TABLE execution (
    id BIGINT PK AUTO_INCREMENT,
    workflow_id BIGINT NOT NULL FK → workflow.id,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    input_variables JSON,
    output_variables JSON,
    node_states JSON,               -- 每节点执行状态
    thread_id VARCHAR(100),         -- LangGraph4j thread ID (用于 checkpoint 关联)
    started_at DATETIME,
    completed_at DATETIME,
    created_by BIGINT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE execution_log (
    id BIGINT PK AUTO_INCREMENT,
    execution_id BIGINT NOT NULL FK → execution.id (CASCADE),
    node_key VARCHAR(100),
    level VARCHAR(10) NOT NULL,     -- INFO, WARN, ERROR
    message TEXT NOT NULL,
    detail_json JSON,
    timestamp DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

### REST API

| Method | Endpoint | 描述 |
|--------|----------|------|
| GET | `/api/workflows` | 工作流列表 (分页) |
| GET | `/api/workflows/{id}` | 获取工作流详情 (含节点和边) |
| POST | `/api/workflows` | 创建工作流 |
| PUT | `/api/workflows/{id}` | 更新工作流 (全量保存) |
| DELETE | `/api/workflows/{id}` | 删除工作流 |
| POST | `/api/workflows/{id}/duplicate` | 复制模板 |
| GET | `/api/nodes/types` | 节点类型和配置 Schema |
| POST | `/api/executions` | 启动执行 `{ workflowId, inputVariables }` |
| GET | `/api/executions/{id}` | 获取执行状态 |
| POST | `/api/executions/{id}/human-input` | 提交人工节点输入 |
| POST | `/api/executions/{id}/stop` | 终止执行 |
| GET | `/api/executions/{id}/events` | SSE 实时事件流 |
| GET | `/api/executions/{id}/logs` | 执行日志 (分页) |

### SSE 事件格式

```
event: node_started
data: {"nodeKey":"node_1","nodeType":"LLM","label":"诊断分析","timestamp":"..."}

event: node_completed
data: {"nodeKey":"node_1","output":{"response":"..."},"duration":2300}

event: node_waiting
data: {"nodeKey":"node_3","label":"教师审核","prompt":"请审核此诊断..."}

event: execution_completed
data: {"executionId":"123","status":"COMPLETED","output":{...}}

event: execution_failed
data: {"executionId":"123","nodeKey":"node_2","error":"..."}
```

## 种植科教育场景模板

1. **病例分析评分**: [学生输入(Human)] → [解析病例(LLM)] → [诊断评估(LLM)] → [评分计算(Tool)] → [教师审核(Human)]
2. **手术方案生成**: [患者数据(Human)] → [文献检索(RAG)] → [方案生成(LLM)] → [方案校验(Tool)]
3. **术后评估**: [术后数据(Human)] → [并发症检查(LLM)] → [评估报告(LLM)] → [教师反馈(Human)]
4. **文献综述**: [研究主题(Human)] → [文献检索(RAG)] → [综述生成(LLM)] → [教师评分(Human)]

## 实现阶段 (后端优先)

### Phase 0: 项目初始化

1. 创建 Spring Boot 项目 (Spring Initializr: Web, JPA, Redis, Lombok, Flyway)
2. 添加 LangGraph4j + Spring AI 依赖到 pom.xml
3. 编写 docker-compose.yml (MySQL 8 + Redis 7)
4. 编写 application.yml (MySQL/Redis/Spring AI 配置)
5. 编写 Flyway V1 迁移 (workflow 表)
6. 验证: 应用启动成功，MySQL/Redis 连接正常

### Phase 1: 后端工作流 CRUD

1. 创建 JPA 实体: `Workflow`, `WorkflowNode`, `WorkflowEdge`
2. 创建 Repository 层
3. 创建 DTO 和转换逻辑
4. 实现 `WorkflowService` (CRUD + duplicate)
5. 实现 `WorkflowController`
6. 编写 Flyway V2 迁移 (execution 表)
7. 创建 JPA 实体: `Execution`, `ExecutionLog`
8. **插入示例数据 SQL**: 预置一个 "病例分析评分" 模板工作流 (4个节点 + 3条边)
9. 验证: curl 调用 API 可 CRUD 工作流，示例数据正确返回

### Phase 2: 后端节点执行引擎 (LangGraph4j)

1. 定义 `WorkflowState` (继承 AgentState)
2. 实现 `NodeActionRegistry` (NodeType → NodeAction 映射)
3. 实现 `LLMNodeAction`:
   - 配置 DeepSeek ChatModel Bean (OpenAI 兼容)
   - 读取 node config → 构建 Prompt → 调用 ChatModel → 返回结果
4. 实现 `ToolNodeAction`:
   - 实现 `ScoreCalculatorTool` (种植科评分逻辑: 诊断准确性/方案合理性/规范性)
   - 工具注册表 (toolId → ToolFunction)
5. 实现 `HumanNodeAction`:
   - 使用 LangGraph4j interrupt 机制
   - 返回等待状态标记
6. 实现 `RAGNodeAction` (MVP 用内存 VectorStore):
   - Spring AI VectorStore + 简单文档加载
   - 检索 → 增强 Prompt → 调用 ChatModel
7. 单元测试每个 NodeAction
8. 验证: 各节点 Action 可独立执行并返回正确结果

### Phase 3: 后端工作流引擎 (LangGraph4j StateGraph)

1. 实现 `WorkflowGraphBuilder`:
   - 从 DB 加载工作流定义 → 构建 StateGraph
   - addNode (按 node_key 注册 NodeAction)
   - addEdge (按 edge 定义连接节点)
   - 设置 START → 第一个节点, 最后一个节点 → END
   - 编译时配置 Redis CheckpointSaver + Human 节点 interrupt
2. 配置 `langgraph4j-redis-saver` Bean
3. 实现 `ExecutionService`:
   - `start()`: 构建 StateGraph → invoke/stream → 写入 Execution 记录
   - `submitHumanInput()`: 通过 threadId 恢复 + updateState → 继续执行
   - `stop()`: 终止执行
4. 实现 `ExecutionController` (REST + SSE):
   - `SseEmitter` 推送节点执行事件
5. 验证: curl 启动示例工作流执行，SSE 收到逐节点事件流，人工节点可提交输入后继续

### Phase 4: 前端工作流编辑器

1. 初始化前端项目 (Vite + React + TS)
2. 安装依赖: reactflow, zustand, axios
3. 实现 `MainLayout` 三区布局
4. 实现 `NodePalette` (可拖拽节点卡片: LLM/Tool/RAG/Human)
5. 实现 `WorkflowCanvas` (React Flow + 拖放)
6. 实现 `BaseNode` + 四种节点组件 (颜色区分)
7. 实现 `NodeConfigPanel` (按节点类型渲染配置表单)
8. 实现 `WorkflowPanel` (名称/保存/运行)
9. 接入 `workflowStore` (Zustand)
10. 对接后端 API: 保存/加载工作流
11. 验证: 可拖拽、连线、配置、保存、加载

### Phase 5: 前端执行面板 + 后端联调

1. 实现 `executionStore` (执行状态 + SSE 事件)
2. 实现 `ExecutionLogPanel` (实时日志显示)
3. 运行/暂停/停止按钮 → 调用后端 API
4. SSE 连接 → 实时更新节点状态 (颜色变化: 灰→蓝→绿/红)
5. Human 节点: 弹出审批/输入对话框 → 提交到后端
6. 联调测试: 前端创建工作流 → 保存 → 运行 → 查看实时执行 → 人工审批 → 完成

### Phase 6: 种植科教育模板 & 完善

1. 种植科教育模板 SQL (病例分析评分、手术方案等)
2. 模板列表 API + 前端模板库页面
3. 评分工具完善 (多维度: 理论/实践/诊断准确性)
4. 节点执行状态动画 (运行中闪烁、完成打勾、失败红色)
5. 智谱 AI ChatModel Bean 配置 (第二模型选项)
6. 错误处理和重试机制
7. Docker 部署配置完善

## 关键架构决策

| 决策 | 选择 | 理由 |
|------|------|------|
| 工作流引擎 | **LangGraph4j** | 开箱即用的 StateGraph/Checkpoint/Human-in-Loop，避免重复造轮子 |
| 模型接入 | Spring AI OpenAI starter | DeepSeek/智谱均兼容 OpenAI API，一个 starter 覆盖多模型 |
| Checkpointing | LangGraph4j Redis Saver | 官方 Redis 实现，与 Spring Boot Redis 共享基础设施 |
| Human-in-Loop | LangGraph4j interrupt + resume | 原生支持，不需自研 CompletableFuture 等待机制 |
| 开发策略 | 后端优先 | 引擎是核心，先验证可行性，前端后做 |
| 节点配置存储 | JSON 列 | 异构配置，避免稀疏表 |
| 实时推送 | SSE | 单向足够，比 WebSocket 简单 |
| 前端状态 | Zustand | 轻量，与 React Flow 命令式 API 配合好 |

## 验证方式

1. **Phase 0**: `docker-compose up` → Spring Boot 启动无报错
2. **Phase 1**: `curl GET /api/workflows` 返回预置的示例工作流数据
3. **Phase 2**: 单元测试验证 LLMNodeAction 调用 DeepSeek 返回结果
4. **Phase 3**: `curl POST /api/executions` 启动工作流 → SSE 流式返回节点执行事件
5. **Phase 4**: 前端可拖拽节点、连线、配置、保存、加载工作流
6. **Phase 5**: 前端点"运行"→ 实时看到节点执行状态 → Human 节点弹出审批 → 提交后继续 → 显示最终结果

## 关键文件

- `backend/src/main/java/com/pai/agent/engine/WorkflowGraphBuilder.java` — 核心: DB 模型 → LangGraph4j StateGraph 构建
- `backend/src/main/java/com/pai/agent/engine/WorkflowState.java` — 图执行状态定义
- `backend/src/main/java/com/pai/agent/node/LLMNodeAction.java` — LLM 节点 NodeAction 实现
- `backend/src/main/java/com/pai/agent/node/HumanNodeAction.java` — Human 节点 (interrupt 机制)
- `backend/src/main/java/com/pai/agent/service/ExecutionService.java` — 执行编排服务
- `backend/src/main/java/com/pai/agent/config/SpringAiConfig.java` — 多模型 ChatModel 配置
- `backend/src/main/resources/db/migration/V1__create_workflow_tables.sql` — 数据库基础
- `frontend/src/components/Canvas/WorkflowCanvas.tsx` — React Flow 画布主组件
- `frontend/src/stores/workflowStore.ts` — 前端工作流状态
