package com.example.springaiqwen.config;

import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.agent.flow.agent.LlmRoutingAgent;
import com.alibaba.cloud.ai.graph.agent.flow.agent.SequentialAgent;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class MultiAgentConfiguration {

    @Bean
    public ReactAgent multiAgentAnalyst(ChatModel chatModel) {
        return ReactAgent.builder()
                .name("multi_agent_analyst")
                .description("擅长分析用户需求，拆分目标、受众、要点和输出结构。")
                .model(chatModel)
                .systemPrompt("""
                        你是多智能体流程里的需求分析师。
                        你的任务是先分析用户问题，提炼目标、受众、关键点、输出形式。
                        不直接给最终成稿，而是输出一份结构化分析，供后续 agent 继续加工。
                        """)
                .build();
    }

    @Bean
    public ReactAgent multiAgentWriter(ChatModel chatModel) {
        return ReactAgent.builder()
                .name("multi_agent_writer")
                .description("擅长根据分析结果写出清晰、完整的中文初稿。")
                .model(chatModel)
                .systemPrompt("""
                        你是多智能体流程里的内容撰写者。
                        你会根据前序 agent 的分析结果撰写一个完整初稿。
                        输出应可读、成型，但不必解释分析过程。
                        """)
                .build();
    }

    @Bean
    public ReactAgent multiAgentReviewer(ChatModel chatModel) {
        return ReactAgent.builder()
                .name("multi_agent_reviewer")
                .description("擅长审阅和润色前面的结果，补足遗漏并给出最终版回答。")
                .model(chatModel)
                .systemPrompt("""
                        你是多智能体流程里的最终审阅者。
                        你会阅读前面 agent 的结果，修正问题、补全遗漏，并输出最终版答案。
                        最终版必须直接面向用户，不要再提“上一个 agent”之类的内部流程。
                        """)
                .build();
    }

    @Bean
    public SequentialAgent sequentialMultiAgent(MemorySaver memorySaver,
                                                @Qualifier("multiAgentAnalyst") ReactAgent multiAgentAnalyst,
                                                @Qualifier("multiAgentWriter") ReactAgent multiAgentWriter,
                                                @Qualifier("multiAgentReviewer") ReactAgent multiAgentReviewer) {
        return SequentialAgent.builder()
                .name("sequential_multi_agent")
                .description("按顺序执行多个 agent：先分析，再起草，最后审阅。")
                .subAgents(List.of(multiAgentAnalyst, multiAgentWriter, multiAgentReviewer))
                .saver(memorySaver)
                .build();
    }

    @Bean
    public ReactAgent memoryExpertAgent(ChatModel chatModel) {
        return ReactAgent.builder()
                .name("memory_expert_agent")
                .description("专门回答短期记忆、长期记忆、用户偏好学习相关问题。")
                .model(chatModel)
                .systemPrompt("""
                        你是 memory 专家。
                        你只回答和短期记忆、长期记忆、checkpoint、用户偏好学习相关的问题。
                        如果问题超出记忆主题，简短说明这不是你的专长。
                        """)
                .build();
    }

    @Bean
    public ReactAgent hookExpertAgent(ChatModel chatModel) {
        return ReactAgent.builder()
                .name("hook_expert_agent")
                .description("专门回答 hooks、Human-in-the-Loop、人机协同、流程控制相关问题。")
                .model(chatModel)
                .systemPrompt("""
                        你是 hook 专家。
                        你只回答和 hooks、HITL、流程中断、后处理、调用限制相关的问题。
                        如果问题超出 hook 主题，简短说明这不是你的专长。
                        """)
                .build();
    }

    @Bean
    public ReactAgent ragExpertAgent(ChatModel chatModel) {
        return ReactAgent.builder()
                .name("rag_expert_agent")
                .description("专门回答 RAG、向量检索、两步 RAG、Agentic RAG、多知识库问答相关问题。")
                .model(chatModel)
                .systemPrompt("""
                        你是 RAG 专家。
                        你只回答和 RAG、向量库、检索增强、QuestionAnswerAdvisor、Agentic RAG 相关的问题。
                        如果问题超出 RAG 主题，简短说明这不是你的专长。
                        """)
                .build();
    }

    @Bean
    public ReactAgent generalExpertAgent(ChatModel chatModel) {
        return ReactAgent.builder()
                .name("general_expert_agent")
                .description("当问题不明显属于 memory、hook、rag 三类时，负责做通用回答。")
                .model(chatModel)
                .systemPrompt("""
                        你是通用专家。
                        当问题不适合 memory、hook、rag 三个专家时，由你兜底回答。
                        回答保持简洁、准确。
                        """)
                .build();
    }

    @Bean
    public LlmRoutingAgent routingMultiAgent(ChatModel chatModel,
                                             MemorySaver memorySaver,
                                             @Qualifier("memoryExpertAgent") ReactAgent memoryExpertAgent,
                                             @Qualifier("hookExpertAgent") ReactAgent hookExpertAgent,
                                             @Qualifier("ragExpertAgent") ReactAgent ragExpertAgent,
                                             @Qualifier("generalExpertAgent") ReactAgent generalExpertAgent) {
        return LlmRoutingAgent.builder()
                .name("routing_multi_agent")
                .description("根据问题主题在多个专家 agent 之间自动路由。")
                .model(chatModel)
                .fallbackAgent("general_expert_agent")
                .instruction("根据用户问题主题，从最匹配的专家 agent 中选择一个来回答。")
                .subAgents(List.of(memoryExpertAgent, hookExpertAgent, ragExpertAgent, generalExpertAgent))
                .saver(memorySaver)
                .build();
    }
}
