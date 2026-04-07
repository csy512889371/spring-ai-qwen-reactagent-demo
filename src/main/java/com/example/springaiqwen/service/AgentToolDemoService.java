package com.example.springaiqwen.service;

import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
import com.example.springaiqwen.dto.AgentChatRequest;
import com.example.springaiqwen.dto.AgentReply;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;

@Service
public class AgentToolDemoService {

    private static final Logger log = LoggerFactory.getLogger(AgentToolDemoService.class);

    private final ReactAgent agentToolDemoAgent;

    public AgentToolDemoService(@Qualifier("agentToolDemoAgent") ReactAgent agentToolDemoAgent) {
        this.agentToolDemoAgent = agentToolDemoAgent;
    }

    public AgentReply chat(AgentChatRequest request) {
        String userId = isBlank(request.userId()) ? "1" : request.userId();
        String threadId = isBlank(request.threadId()) ? UUID.randomUUID().toString() : request.threadId();

        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId(threadId)
                .addMetadata("user_id", userId)
                .build();

        try {
            log.info("Agent-tool demo start: userId={}, threadId={}, message={}",
                    userId, threadId, excerpt(request.message()));
            AssistantMessage response = agentToolDemoAgent.call(request.message(), runnableConfig);
            log.info("Agent-tool demo success: userId={}, threadId={}, reply={}",
                    userId, threadId, excerpt(response.getText()));
            return new AgentReply(response.getText(), userId, threadId);
        }
        catch (GraphRunnerException e) {
            log.error("Agent-tool demo failed: userId={}, threadId={}, error={}",
                    userId, threadId, e.toString(), e);
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "Agent-tool demo execution failed", e);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String excerpt(String text) {
        if (text == null) {
            return "";
        }
        String normalized = text.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= 300) {
            return normalized;
        }
        return normalized.substring(0, 300) + "...";
    }
}
