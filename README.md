# Spring AI Qwen ReactAgent Demo

这是一个用于学习以下内容的 Spring Boot 示例项目：

- Spring AI 基础对话调用
- Spring AI Alibaba `ReactAgent` 智能体
- 千问大模型 `DashScope / Qwen`
- `threadId` 记忆与 `user_id` 上下文传递
- 大模型参数配置化

这个项目是按照 Spring AI Alibaba 的 `ReactAgent` 快速开始思路改造成的 Spring Boot 版本：

- Quick Start: https://java2ai.com/docs/quick-start/
- DashScope ChatModel: https://java2ai.com/en/integration/chatmodels/dashScope/

## 1. 环境要求

- JDK 21+
- Maven 3.9+
- DashScope API Key

## 2. 主要依赖

- `spring-boot-starter-web`
- `spring-ai-alibaba-starter-dashscope`
- `spring-ai-alibaba-agent-framework`

## 3. 配置千问参数

你可以直接改 `application.yml`，也可以用环境变量覆盖：

```bash
export AI_DASHSCOPE_API_KEY=你的DashScopeKey
export AI_QWEN_MODEL=qwen-plus
export AI_QWEN_TEMPERATURE=0.7
export AI_QWEN_TOP_P=0.8
export AI_QWEN_MAX_TOKENS=1000
```

默认配置位置：

- `spring.ai.dashscope.api-key`
- `spring.ai.dashscope.chat.options.model`
- `spring.ai.dashscope.chat.options.temperature`
- `spring.ai.dashscope.chat.options.top-p`
- `spring.ai.dashscope.chat.options.max-tokens`
- `app.ai.qwen.default-system-prompt`
- `app.agent.system-prompt`
- `app.agent.max-model-calls`

## 4. 启动项目

```bash
mvn spring-boot:run
```

默认端口是 `8123`。

## 5. 接口说明

### 5.1 普通 Spring AI 对话

接口：

```text
POST /api/learning/chat
```

示例：

```bash
curl --location 'http://localhost:8123/api/learning/chat' \
--header 'Content-Type: application/json' \
--data '{
  "message": "请用 3 句话解释什么是 Spring AI"
}'
```

### 5.2 ReactAgent 智能体对话

接口：

```text
POST /api/learning/agent
```

这个接口演示了：

- `ReactAgent`
- `MemorySaver` 短期记忆
- `RunnableConfig.threadId`
- `RunnableConfig.metadata("user_id")`
- 工具调用 `getUserLocation` 和 `getWeatherForLocation`

第一次调用：

```bash
curl --location 'http://localhost:8123/api/learning/agent' \
--header 'Content-Type: application/json' \
--data '{
  "message": "今天天气怎么样？",
  "userId": "1",
  "threadId": "demo-thread-001"
}'
```

第二次继续同一个会话：

```bash
curl --location 'http://localhost:8123/api/learning/agent' \
--header 'Content-Type: application/json' \
--data '{
  "message": "那明天呢？",
  "userId": "1",
  "threadId": "demo-thread-001"
}'
```

### 5.3 短期记忆示例

短期记忆本质上是：

- 依赖 `MemorySaver`
- 依赖同一个 `threadId`
- 适合保存当前会话上下文
- 换了 `threadId` 一般就不延续

你可以直接复用 `/api/learning/agent` 来体验短期记忆。

第一轮：

```bash
curl --location 'http://localhost:8123/api/learning/agent' \
--header 'Content-Type: application/json' \
--data '{
  "message": "我现在在杭州，帮我记住这次聊天上下文",
  "userId": "1",
  "threadId": "short-memory-001"
}'
```

第二轮，同一个 `threadId`：

```bash
curl --location 'http://localhost:8123/api/learning/agent' \
--header 'Content-Type: application/json' \
--data '{
  "message": "我刚才说我在哪里？",
  "userId": "1",
  "threadId": "short-memory-001"
}'
```

如果你改成新的 `threadId`，短期记忆通常就不会延续：

```bash
curl --location 'http://localhost:8123/api/learning/agent' \
--header 'Content-Type: application/json' \
--data '{
  "message": "我刚才说我在哪里？",
  "userId": "1",
  "threadId": "short-memory-002"
}'
```

### 5.4 长期记忆示例

长期记忆本质上是：

- 依赖 `Store`
- 依赖 `userId`
- 可以跨 `threadId`
- 适合存用户偏好、固定资料、长期习惯

接口：

```text
POST /api/learning/agent/long-memory-demo
GET /api/learning/agent/long-memory?userId=...
```

第一轮，保存长期记忆：

```bash
curl --location 'http://localhost:8123/api/learning/agent/long-memory-demo' \
--header 'Content-Type: application/json' \
--data '{
  "message": "记住，我最喜欢的饮料是咖啡",
  "userId": "1",
  "threadId": "long-memory-save-001"
}'
```

第二轮，换一个新的 `threadId` 再问：

```bash
curl --location 'http://localhost:8123/api/learning/agent/long-memory-demo' \
--header 'Content-Type: application/json' \
--data '{
  "message": "你记得我最喜欢的饮料吗？",
  "userId": "1",
  "threadId": "long-memory-read-002"
}'
```

第三步，直接查看 store 里存了什么：

```bash
curl --location 'http://localhost:8123/api/learning/agent/long-memory?userId=1'
```

### 5.5 用户偏好学习示例

这个示例更贴近文档里的“用户偏好学习”：

- 用户不需要显式说“保存到长期记忆”
- 只要在对话里说出明显偏好，例如“我喜欢咖啡”“以后默认用正式语气”
- `UserPreferenceLearningHook` 会自动学习并保存
- 下次即使换了新的 `threadId`，也能继续带着这些偏好回答

接口：

```text
POST /api/learning/agent/preference-demo
GET /api/learning/agent/preferences?userId=...
```

第一轮，用户暴露偏好：

```bash
curl --location 'http://localhost:8123/api/learning/agent/preference-demo' \
--header 'Content-Type: application/json' \
--data '{
  "message": "我喜欢喝咖啡，以后推荐饮品时优先考虑咖啡。",
  "userId": "1",
  "threadId": "preference-demo-001"
}'
```

第二轮，换一个新的 `threadId` 再问：

```bash
curl --location 'http://localhost:8123/api/learning/agent/preference-demo' \
--header 'Content-Type: application/json' \
--data '{
  "message": "你推荐我喝什么饮料？",
  "userId": "1",
  "threadId": "preference-demo-002"
}'
```

第三步，查看系统学到了哪些偏好：

```bash
curl --location 'http://localhost:8123/api/learning/agent/preferences?userId=1'
```

你也可以再试一个表达风格偏好：

```bash
curl --location 'http://localhost:8123/api/learning/agent/preference-demo' \
--header 'Content-Type: application/json' \
--data '{
  "message": "以后默认用更正式、更简洁的语气回答我。",
  "userId": "1",
  "threadId": "preference-demo-003"
}'
```

### 5.6 Skills 示例

这个示例演示：

- `ClasspathSkillRegistry` 从 `src/main/resources/skills` 自动加载 skills
- `SkillsAgentHook` 自动把可用 skill 暴露给 agent
- 当用户问题和 skill 描述匹配时，agent 可以调用 `read_skill` 读取对应 `SKILL.md`

接口：

```text
POST /api/learning/agent/skills-demo
GET /api/learning/agent/skills
```

先查看系统当前加载了哪些 skill：

```bash
curl --location 'http://localhost:8123/api/learning/agent/skills'
```

再触发一个明显匹配学习计划 skill 的请求：

```bash
curl --location 'http://localhost:8123/api/learning/agent/skills-demo' \
--header 'Content-Type: application/json' \
--data '{
  "message": "我是初学者，帮我制定一个 Spring AI 学习计划，按阶段拆开。",
  "userId": "1",
  "threadId": "skills-demo-001"
}'
```

当前项目内置了一个 classpath skill：

- `spring-ai-study-plan`

skill 文件位置：

- `src/main/resources/skills/spring-ai-study-plan/SKILL.md`

### 5.7 RAG 示例

这里补了两种 RAG：

- 两步 RAG：固定先检索，再把检索结果拼进 prompt 回答
- Agentic RAG：把知识库检索做成 `searchKnowledge` tool，由 agent 自己决定什么时候查

接口：

```text
POST /api/learning/rag/two-step
GET /api/learning/rag/search-preview?query=...
POST /api/learning/agent/rag-demo
```

先看某个问题会召回哪些知识片段：

```bash
curl --location 'http://localhost:8123/api/learning/rag/search-preview?query=这个项目里有哪几类 hooks'
```

两步 RAG 示例：

```bash
curl --location 'http://localhost:8123/api/learning/rag/two-step' \
--header 'Content-Type: application/json' \
--data '{
  "message": "这个项目里已经实现了哪些和记忆有关的能力？"
}'
```

Agentic RAG 示例：

```bash
curl --location 'http://localhost:8123/api/learning/agent/rag-demo' \
--header 'Content-Type: application/json' \
--data '{
  "message": "这个项目里 skill 示例是做什么的？",
  "userId": "1",
  "threadId": "rag-agent-demo-001"
}'
```

适合场景：

- 两步 RAG：FAQ、手册问答、固定流程检索增强
- Agentic RAG：复杂问题拆解、多轮检索、需要 agent 自己决定是否查知识库

### 5.8 Multi-Agent 示例

这里补了两个最典型的 multi-agent 模式：

- `SequentialAgent`：多个 agent 固定按顺序协作
- `LlmRoutingAgent`：由模型自动判断把问题路由给哪个专家 agent

接口：

```text
POST /api/learning/agent/multi-agent/sequential
POST /api/learning/agent/multi-agent/routing
```

顺序协作示例：

```bash
curl --location 'http://localhost:8123/api/learning/agent/multi-agent/sequential' \
--header 'Content-Type: application/json' \
--data '{
  "message": "帮我写一段面向团队内部分享的说明，介绍为什么这个项目里要同时演示 hook、interceptor 和 skill。",
  "userId": "1",
  "threadId": "multi-agent-sequential-001"
}'
```

这个 demo 里会经历三步：

- `multi_agent_analyst`：拆解需求
- `multi_agent_writer`：写初稿
- `multi_agent_reviewer`：输出最终版

LLM 路由示例：

```bash
curl --location 'http://localhost:8123/api/learning/agent/multi-agent/routing' \
--header 'Content-Type: application/json' \
--data '{
  "message": "长期记忆和短期记忆的区别是什么？",
  "userId": "1",
  "threadId": "multi-agent-routing-001"
}'
```

这个 demo 里内置了几个专家 agent：

- `memory_expert_agent`
- `hook_expert_agent`
- `rag_expert_agent`
- `general_expert_agent`

适合场景：

- `SequentialAgent`：流程固定、角色明确，例如分析 -> 起草 -> 审核
- `LlmRoutingAgent`：问题类型不固定，需要先选专家

### 5.9 Agent-Tool 示例

这个示例演示“把一个子 Agent 包装成 Tool，再由主 Agent 调用”。

当前实现里：

- `studyPlanToolAgent` 是子 agent
- 通过 `AgentTool.create(studyPlanToolAgent)` 包成了 tool
- `agentToolDemoAgent` 是主 agent，遇到学习计划类问题时会调用这个子 agent tool

接口：

```text
POST /api/learning/agent/agent-tool-demo
```

示例：

```bash
curl --location 'http://localhost:8123/api/learning/agent/agent-tool-demo' \
--header 'Content-Type: application/json' \
--data '{
  "message": "帮我做一个 14 天的 Spring AI 学习计划，我是初学者。",
  "userId": "1",
  "threadId": "agent-tool-demo-001"
}'
```

这个示例里，子 agent 定义了：

- `inputType`: `StudyPlanToolInput`
- `outputType`: `StudyPlanToolOutput`

所以它很适合用来演示：

- 主 agent 不直接做所有事，而是调用“专家子 agent”
- 子 agent 也可以有自己的结构化输入输出约束
- 当某类任务本身就像一个独立能力模块时，可以优先考虑 agent-tool

### 5.10 Workflow 示例

这个示例演示最基础的图工作流：

- `classify`：先分类
- 条件边路由到不同处理节点
- `learn_handler` / `support_handler` / `fallback_handler`：分支处理
- `finalize`：统一汇总最终结果

接口：

```text
POST /api/learning/workflow/demo
```

学习规划类请求：

```bash
curl --location 'http://localhost:8123/api/learning/workflow/demo' \
--header 'Content-Type: application/json' \
--data '{
  "message": "帮我规划一下 Spring AI 的学习路线",
  "threadId": "workflow-demo-001"
}'
```

问题排查类请求：

```bash
curl --location 'http://localhost:8123/api/learning/workflow/demo' \
--header 'Content-Type: application/json' \
--data '{
  "message": "这个项目启动时报错了，帮我给个排查流程",
  "threadId": "workflow-demo-002"
}'
```

这个 demo 适合看三件事：

- state 如何在节点之间传递
- 条件边如何决定下一步走哪个节点
- finalize 节点如何统一收口输出

### 5.11 获取完整状态 `invoke`

接口：

```text
POST /api/learning/agent/invoke
```

这个接口适合调试 agent 过程，会返回：

- 最终回答
- 消息链路
- tool call 次数
- state keys 和摘要

示例：

```bash
curl --location 'http://localhost:8123/api/learning/agent/invoke' \
--header 'Content-Type: application/json' \
--data '{
  "message": "今天天气怎么样？",
  "userId": "1",
  "threadId": "invoke-demo-001"
}'
```

### 5.12 查看记忆快照

接口：

```text
GET /api/learning/agent/memory?threadId=...
```

示例：

```bash
curl --location 'http://localhost:8123/api/learning/agent/memory?threadId=invoke-demo-001'
```

### 5.13 结构化输出 `outputType`

接口：

```text
POST /api/learning/agent/structured-weather
```

示例：

```bash
curl --location 'http://localhost:8123/api/learning/agent/structured-weather' \
--header 'Content-Type: application/json' \
--data '{
  "message": "今天天气怎么样？",
  "userId": "1"
}'
```

### 5.14 自定义 JSON Schema 输出

接口：

```text
POST /api/learning/agent/schema-content
```

示例：

```bash
curl --location 'http://localhost:8123/api/learning/agent/schema-content' \
--header 'Content-Type: application/json' \
--data '{
  "message": "生成一段偏正式的发布说明",
  "systemPrompt": "你是内容助手"
}'
```

### 5.15 Hook 示例

接口：

```text
POST /api/learning/agent/hook-demo
```

这个接口演示：

- `ToolCallLimitHook`
- 自定义 `FinalAnswerDecorationHook`

示例：

```bash
curl --location 'http://localhost:8123/api/learning/agent/hook-demo' \
--header 'Content-Type: application/json' \
--data '{
  "message": "今天天气怎么样？",
  "userId": "1"
}'
```

如果 hook 生效，最终回答末尾会追加一段：

```text
[Hook示例] 这段补充说明是在模型生成回答之后，由 hook 统一追加的。
```

### 5.16 Interceptor 示例

接口：

```text
POST /api/learning/agent/interceptor-demo
```

这个接口演示：

- `RoleAwareModelInterceptor` 动态改写 `systemMessage`
- `ToolTracingInterceptor` 记录工具调用开始、结束和耗时

`beginner` 示例：

```bash
curl --location 'http://localhost:8123/api/learning/agent/interceptor-demo' \
--header 'Content-Type: application/json' \
--data '{
  "message": "今天天气怎么样？",
  "userId": "1",
  "userRole": "beginner"
}'
```

`expert` 示例：

```bash
curl --location 'http://localhost:8123/api/learning/agent/interceptor-demo' \
--header 'Content-Type: application/json' \
--data '{
  "message": "今天天气怎么样？",
  "userId": "1",
  "userRole": "expert"
}'
```

### 5.17 Human-in-the-Loop 示例

接口：

```text
POST /api/learning/agent/hitl-demo/start
POST /api/learning/agent/hitl-demo/feedback
```

这个接口演示：

- agent 先决定是否调用敏感工具 `sendNotification`
- `HumanInTheLoopHook` 在执行前中断
- 人工审批后继续执行

第一步，发起请求：

```bash
curl --location 'http://localhost:8123/api/learning/agent/hitl-demo/start' \
--header 'Content-Type: application/json' \
--data '{
  "message": "给张三发送通知：今晚 8 点开会",
  "userId": "1"
}'
```

如果触发人工审批，返回里会有：

- `threadId`
- `interrupted=true`
- `pendingApprovals[].toolCallId`
- `pendingApprovals[].arguments`

第二步，审批通过：

```bash
curl --location 'http://localhost:8123/api/learning/agent/hitl-demo/feedback' \
--header 'Content-Type: application/json' \
--data '{
  "threadId": "上一步返回的 threadId",
  "feedbacks": [
    {
      "toolCallId": "上一步返回的 toolCallId",
      "approved": true
    }
  ]
}'
```

第三步，拒绝执行：

```bash
curl --location 'http://localhost:8123/api/learning/agent/hitl-demo/feedback' \
--header 'Content-Type: application/json' \
--data '{
  "threadId": "上一步返回的 threadId",
  "feedbacks": [
    {
      "toolCallId": "上一步返回的 toolCallId",
      "approved": false,
      "reason": "收件人未确认"
    }
  ]
}'
```

第四步，人工修改参数后执行：

```bash
curl --location 'http://localhost:8123/api/learning/agent/hitl-demo/feedback' \
--header 'Content-Type: application/json' \
--data '{
  "threadId": "上一步返回的 threadId",
  "feedbacks": [
    {
      "toolCallId": "上一步返回的 toolCallId",
      "approved": false,
      "editedArguments": "{\"recipient\":\"李四\",\"content\":\"今晚 9 点开会\"}",
      "reason": "改成发给李四"
    }
  ]
}'
```

## 6. 代码结构

```text
src/main/java/com/example/springaiqwen
├── config
│   ├── ChatClientConfiguration.java
│   └── ReactAgentConfiguration.java
├── controller
│   └── LearningController.java
├── dto
│   ├── AgentChatRequest.java
│   ├── AgentInvokeReply.java
│   ├── AgentMemoryReply.java
│   ├── HitlAgentReply.java
│   ├── InterceptorAgentRequest.java
│   └── StructuredWeatherReply.java
├── hook
│   └── FinalAnswerDecorationHook.java
├── interceptor
│   ├── RoleAwareModelInterceptor.java
│   └── ToolTracingInterceptor.java
├── properties
│   ├── AgentProperties.java
│   └── ChatModelLoggingProperties.java
├── service
│   ├── AgentMemoryService.java
│   ├── ReactAgentService.java
│   ├── SimpleChatService.java
│   └── StructuredOutputService.java
└── tool
    ├── NotificationTool.java
    ├── UserLocationTool.java
    └── WeatherForLocationTool.java
```

## 7. 学习建议

你可以继续做这些扩展：

- 把 mock 天气工具替换成真实天气 API
- 把 `MemorySaver` 换成 Redis 或数据库持久化
- 给 `ReactAgent` 增加 `outputType`
- 增加更多工具，比如日历、搜索、数据库查询
