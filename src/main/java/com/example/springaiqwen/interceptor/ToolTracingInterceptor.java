package com.example.springaiqwen.interceptor;

import com.alibaba.cloud.ai.graph.agent.interceptor.ToolCallExecutionContext;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolCallHandler;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolCallRequest;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolCallResponse;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ToolTracingInterceptor extends ToolInterceptor {

    private static final Logger log = LoggerFactory.getLogger(ToolTracingInterceptor.class);

    @Override
    public ToolCallResponse interceptToolCall(ToolCallRequest request, ToolCallHandler handler) {
        long start = System.currentTimeMillis();
        String threadId = request.getExecutionContext()
                .flatMap(ToolCallExecutionContext::threadId)
                .orElse("unknown");

        log.info("ToolInterceptor start: threadId={}, tool={}, arguments={}",
                threadId, request.getToolName(), excerpt(request.getArguments()));
        try {
            ToolCallResponse response = handler.call(request);
            log.info("ToolInterceptor success: threadId={}, tool={}, durationMs={}, result={}",
                    threadId, request.getToolName(), System.currentTimeMillis() - start, excerpt(response.getResult()));
            return response;
        }
        catch (Exception e) {
            log.error("ToolInterceptor failed: threadId={}, tool={}, durationMs={}, error={}",
                    threadId, request.getToolName(), System.currentTimeMillis() - start, e.toString(), e);
            return ToolCallResponse.error(request.getToolCallId(), request.getToolName(), "工具执行失败，请稍后重试");
        }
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

    @Override
    public String getName() {
        return "ToolTracing";
    }
}
