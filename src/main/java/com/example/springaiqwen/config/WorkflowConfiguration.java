package com.example.springaiqwen.config;

import com.alibaba.cloud.ai.graph.CompiledGraph;
import com.alibaba.cloud.ai.graph.CompileConfig;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.StateGraph;
import com.alibaba.cloud.ai.graph.action.Command;
import com.alibaba.cloud.ai.graph.checkpoint.config.SaverConfig;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.exception.GraphStateException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

import static com.alibaba.cloud.ai.graph.StateGraph.END;
import static com.alibaba.cloud.ai.graph.StateGraph.START;

@Configuration
public class WorkflowConfiguration {

    @Bean
    public CompiledGraph workflowDemoGraph(MemorySaver memorySaver) throws GraphStateException {
        StateGraph graph = new StateGraph("workflow_demo_graph", HashMap::new);

        graph.addNode("classify", com.alibaba.cloud.ai.graph.action.AsyncNodeActionWithConfig.node_async(this::classify));
        graph.addNode("learn_handler", com.alibaba.cloud.ai.graph.action.AsyncNodeActionWithConfig.node_async(this::handleLearn));
        graph.addNode("support_handler", com.alibaba.cloud.ai.graph.action.AsyncNodeActionWithConfig.node_async(this::handleSupport));
        graph.addNode("fallback_handler", com.alibaba.cloud.ai.graph.action.AsyncNodeActionWithConfig.node_async(this::handleFallback));
        graph.addNode("finalize", com.alibaba.cloud.ai.graph.action.AsyncNodeActionWithConfig.node_async(this::finalizeAnswer));

        graph.addEdge(START, "classify");
        graph.addConditionalEdges("classify", com.alibaba.cloud.ai.graph.action.AsyncCommandAction.node_async(this::route), Map.of(
                "learn", "learn_handler",
                "support", "support_handler",
                "fallback", "fallback_handler"
        ));
        graph.addEdge("learn_handler", "finalize");
        graph.addEdge("support_handler", "finalize");
        graph.addEdge("fallback_handler", "finalize");
        graph.addEdge("finalize", END);

        CompileConfig compileConfig = CompileConfig.builder()
                .saverConfig(SaverConfig.builder().register(memorySaver).build())
                .build();
        return graph.compile(compileConfig);
    }

    private Map<String, Object> classify(OverAllState state, com.alibaba.cloud.ai.graph.RunnableConfig config) {
        String message = readText(state, "message");
        String normalized = message.toLowerCase();

        String category;
        String analysis;
        if (containsAny(normalized, "学习", "路线", "计划", "roadmap", "study", "教程")) {
            category = "learn";
            analysis = "识别为学习规划类问题，适合输出阶段计划和练习路径。";
        }
        else if (containsAny(normalized, "报错", "错误", "异常", "失败", "排查", "debug")) {
            category = "support";
            analysis = "识别为问题排查类请求，适合输出定位思路和排查步骤。";
        }
        else {
            category = "fallback";
            analysis = "未命中特定流程，走通用兜底分支。";
        }

        return Map.of(
                "category", category,
                "analysis", analysis
        );
    }

    private Command route(OverAllState state, com.alibaba.cloud.ai.graph.RunnableConfig config) {
        String category = String.valueOf(state.value("category").orElse("fallback"));
        return new Command(category);
    }

    private Map<String, Object> handleLearn(OverAllState state, com.alibaba.cloud.ai.graph.RunnableConfig config) {
        String message = readText(state, "message");
        return Map.of(
                "draft", """
                        学习工作流建议：
                        1. 先掌握基础概念和最小可运行示例
                        2. 再补工具、记忆、RAG、workflow 等高级特性
                        3. 每学一个能力就做一个接口级 demo
                        当前请求：%s
                        """.formatted(message)
        );
    }

    private Map<String, Object> handleSupport(OverAllState state, com.alibaba.cloud.ai.graph.RunnableConfig config) {
        String message = readText(state, "message");
        return Map.of(
                "draft", """
                        排查工作流建议：
                        1. 先确认报错位置和触发入口
                        2. 再确认依赖版本、输入参数、状态流转
                        3. 最后补日志和最小复现
                        当前问题：%s
                        """.formatted(message)
        );
    }

    private Map<String, Object> handleFallback(OverAllState state, com.alibaba.cloud.ai.graph.RunnableConfig config) {
        String message = readText(state, "message");
        return Map.of(
                "draft", """
                        通用工作流建议：
                        1. 先明确目标
                        2. 再选择对应能力模块
                        3. 最后输出最小可验证结果
                        当前请求：%s
                        """.formatted(message)
        );
    }

    private Map<String, Object> finalizeAnswer(OverAllState state, com.alibaba.cloud.ai.graph.RunnableConfig config) {
        String category = String.valueOf(state.value("category").orElse("fallback"));
        String analysis = String.valueOf(state.value("analysis").orElse(""));
        String draft = String.valueOf(state.value("draft").orElse(""));
        String finalAnswer = """
                Workflow 已完成。
                分类结果：%s
                分析结论：%s

                处理结果：
                %s
                """.formatted(category, analysis, draft);
        return Map.of("finalAnswer", finalAnswer);
    }

    private String readText(OverAllState state, String key) {
        return String.valueOf(state.value(key).orElse(""));
    }

    private boolean containsAny(String text, String... patterns) {
        for (String pattern : patterns) {
            if (text.contains(pattern)) {
                return true;
            }
        }
        return false;
    }
}
