package com.example.springaiqwen.service;

import com.alibaba.cloud.ai.graph.CompiledGraph;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.example.springaiqwen.dto.AgentChatRequest;
import com.example.springaiqwen.dto.WorkflowReply;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;

@Service
public class WorkflowDemoService {

    private final CompiledGraph workflowDemoGraph;

    public WorkflowDemoService(@Qualifier("workflowDemoGraph") CompiledGraph workflowDemoGraph) {
        this.workflowDemoGraph = workflowDemoGraph;
    }

    public WorkflowReply run(AgentChatRequest request) {
        String threadId = request.threadId() == null || request.threadId().isBlank()
                ? UUID.randomUUID().toString()
                : request.threadId();

        RunnableConfig config = RunnableConfig.builder()
                .threadId(threadId)
                .build();

        OverAllState state = workflowDemoGraph.invoke(Map.of("message", request.message()), config)
                .orElseThrow(() -> new ResponseStatusException(INTERNAL_SERVER_ERROR, "Workflow returned empty state"));

        String category = String.valueOf(state.value("category").orElse(""));
        String analysis = String.valueOf(state.value("analysis").orElse(""));
        String draft = String.valueOf(state.value("draft").orElse(""));
        String finalAnswer = String.valueOf(state.value("finalAnswer").orElse(""));

        Map<String, String> summary = new LinkedHashMap<>();
        summary.put("message", excerpt(request.message()));
        summary.put("category", category);
        summary.put("analysis", excerpt(analysis));
        summary.put("draft", excerpt(draft));
        summary.put("finalAnswer", excerpt(finalAnswer));

        return new WorkflowReply(category, analysis, draft, finalAnswer, summary);
    }

    private String excerpt(String text) {
        if (text == null) {
            return "";
        }
        String normalized = text.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= 200) {
            return normalized;
        }
        return normalized.substring(0, 200) + "...";
    }
}
