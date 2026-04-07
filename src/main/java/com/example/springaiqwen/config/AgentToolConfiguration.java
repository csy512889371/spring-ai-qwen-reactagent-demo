package com.example.springaiqwen.config;

import com.alibaba.cloud.ai.graph.agent.AgentTool;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.example.springaiqwen.dto.StudyPlanToolInput;
import com.example.springaiqwen.dto.StudyPlanToolOutput;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AgentToolConfiguration {

    @Bean
    public ReactAgent studyPlanToolAgent(ChatModel chatModel) {
        return ReactAgent.builder()
                .name("study_plan_tool_agent")
                .description("根据 topic、level、days 生成结构化学习计划。适合学习路线、练习路径、阶段安排类问题。")
                .model(chatModel)
                .instruction("你是一个只负责生成学习计划的子 agent。输出保持简洁、结构化、可执行。")
                .inputType(StudyPlanToolInput.class)
                .outputType(StudyPlanToolOutput.class)
                .build();
    }

    @Bean
    public ToolCallback studyPlanAgentTool(@Qualifier("studyPlanToolAgent") ReactAgent studyPlanToolAgent) {
        return AgentTool.create(studyPlanToolAgent);
    }

    @Bean
    public ReactAgent agentToolDemoAgent(ChatModel chatModel,
                                         MemorySaver memorySaver,
                                         @Qualifier("studyPlanAgentTool") ToolCallback studyPlanAgentTool) {
        return ReactAgent.builder()
                .name("agent_tool_demo_agent")
                .model(chatModel)
                .systemPrompt("""
                        你是一个用于演示 agent-tool 的中文助理。
                        当用户要求制定学习计划、阶段路线、练习路径时，优先调用 study_plan_tool_agent 这个工具。
                        调用时请尽量抽取 topic、level、days 这三个字段。
                        如果用户没有给出 days，可以自行给出一个合理默认值，例如 7 或 14。
                        最终回答时先给出计划，再补一句说明这是通过子 agent 工具生成的。
                        """)
                .tools(studyPlanAgentTool)
                .saver(memorySaver)
                .build();
    }
}
