package com.example.springaiqwen.config;

import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.example.springaiqwen.tool.SearchKnowledgeTool;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

@Configuration
public class RagConfiguration {

    @Bean
    public VectorStore ragVectorStore(EmbeddingModel embeddingModel) {
        SimpleVectorStore vectorStore = SimpleVectorStore.builder(embeddingModel).build();
        vectorStore.add(List.of(
                new Document("""
                        这个项目是一个 Spring Boot 学习示例，核心主题包括 Spring AI 基础对话、Qwen 大模型接入、ReactAgent、多轮记忆、工具调用和参数配置化。
                        默认启动端口是 8123。
                        """, Map.of("title", "项目概览", "source", "rag-demo")),
                new Document("""
                        项目里有天气类 ReactAgent 示例。
                        当用户没有明确给出城市时，agent 会先调用 getUserLocation 推断城市，再调用 getWeatherForLocation 查询天气。
                        这是一个典型的多工具协作场景。
                        """, Map.of("title", "天气工具示例", "source", "rag-demo")),
                new Document("""
                        短期记忆依赖 MemorySaver 和 threadId。
                        长期记忆依赖 Store 和 userId。
                        用户偏好学习示例会把用户提到的饮料、风格、默认选择等偏好写入长期记忆。
                        """, Map.of("title", "记忆体系", "source", "rag-demo")),
                new Document("""
                        项目里有 hooks 示例，包括 ToolCallLimitHook、FinalAnswerDecorationHook 和 HumanInTheLoopHook。
                        hook 适合做流程控制、统一后处理、人审中断等横切逻辑。
                        """, Map.of("title", "Hooks 示例", "source", "rag-demo")),
                new Document("""
                        项目里有 interceptors 示例，包括 RoleAwareModelInterceptor 和 ToolTracingInterceptor。
                        interceptor 更偏向单次模型调用或工具调用的请求改写、日志、审计、异常处理。
                        """, Map.of("title", "Interceptors 示例", "source", "rag-demo")),
                new Document("""
                        项目里已经加入 skills 示例。
                        spring-ai-study-plan 这个 skill 用于在用户询问 Spring AI 学习路线、阶段计划、练习路径时，输出结构化学习计划。
                        skill 文件位于 src/main/resources/skills/spring-ai-study-plan/SKILL.md。
                        """, Map.of("title", "Skills 示例", "source", "rag-demo")),
                new Document("""
                        项目里有 Human-in-the-Loop 示例。
                        当用户要求发送通知时，agent 会准备调用 sendNotification，但在真正执行前会被 HumanInTheLoopHook 中断，等待人工审批或修改参数后再继续。
                        """, Map.of("title", "HITL 示例", "source", "rag-demo")),
                new Document("""
                        RAG 场景里可以分成两类。
                        两步 RAG 是固定先检索、再把检索结果拼进 prompt 让模型回答，适合 FAQ、知识库问答。
                        Agentic RAG 是把检索能力做成 tool，由 agent 自己决定何时检索、检索几次、如何结合结果，适合多步推理和复杂任务。
                        """, Map.of("title", "RAG 分类", "source", "rag-demo"))
        ));
        return vectorStore;
    }

    @Bean
    public ToolCallback searchKnowledge(SearchKnowledgeTool searchKnowledgeTool) {
        return FunctionToolCallback.builder("searchKnowledge", searchKnowledgeTool)
                .description("从内置知识库检索与问题相关的内容。调用时必须提供 query 字段。")
                .inputType(SearchKnowledgeTool.Request.class)
                .build();
    }

    @Bean
    public ReactAgent ragAgent(ChatModel chatModel,
                               MemorySaver memorySaver,
                               ToolCallback searchKnowledge) {
        return ReactAgent.builder()
                .name("rag_agent")
                .model(chatModel)
                .systemPrompt("""
                        你是一个用于演示 Agentic RAG 的中文助理。
                        当用户询问本项目已经实现了什么、某个功能怎么用、RAG/Hook/Memory/Skill 等知识性问题时，优先调用 searchKnowledge 检索知识库。
                        如果检索结果足够回答，就基于检索结果给出结论。
                        如果知识库里没有明确答案，要明确说明“当前内置知识库没有这部分信息”。
                        回答时优先简洁、准确，不要编造项目中不存在的能力。
                        """)
                .tools(searchKnowledge)
                .saver(memorySaver)
                .build();
    }
}
