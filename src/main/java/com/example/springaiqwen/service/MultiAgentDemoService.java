package com.example.springaiqwen.service;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.Agent;
import com.alibaba.cloud.ai.graph.agent.flow.agent.LlmRoutingAgent;
import com.alibaba.cloud.ai.graph.agent.flow.agent.SequentialAgent;
import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
import com.example.springaiqwen.dto.AgentChatRequest;
import com.example.springaiqwen.dto.AgentReply;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;

@Service
public class MultiAgentDemoService {

    private static final Logger log = LoggerFactory.getLogger(MultiAgentDemoService.class);

    private final SequentialAgent sequentialMultiAgent;
    private final LlmRoutingAgent routingMultiAgent;

    public MultiAgentDemoService(@Qualifier("sequentialMultiAgent") SequentialAgent sequentialMultiAgent,
                                 @Qualifier("routingMultiAgent") LlmRoutingAgent routingMultiAgent) {
        this.sequentialMultiAgent = sequentialMultiAgent;
        this.routingMultiAgent = routingMultiAgent;
    }

    public AgentReply sequential(AgentChatRequest request) {
        return execute(sequentialMultiAgent, request, "Sequential multi-agent");
    }

    public AgentReply routing(AgentChatRequest request) {
        return execute(routingMultiAgent, request, "Routing multi-agent");
    }

    @SuppressWarnings("unchecked")
    private AgentReply execute(Agent agent, AgentChatRequest request, String logPrefix) {
        String userId = isBlank(request.userId()) ? "1" : request.userId();
        String threadId = isBlank(request.threadId()) ? UUID.randomUUID().toString() : request.threadId();

        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId(threadId)
                .addMetadata("user_id", userId)
                .build();

        try {
            log.info("{} start: userId={}, threadId={}, message={}",
                    logPrefix, userId, threadId, excerpt(request.message()));
            Optional<OverAllState> result = agent.invoke(request.message(), runnableConfig);
            OverAllState state = result.orElseThrow(() ->
                    new ResponseStatusException(INTERNAL_SERVER_ERROR, logPrefix + " returned empty state"));
            List<Message> messages = state.value("messages", List.class)
                    .map(value -> (List<Message>) value)
                    .orElse(List.of());
            String content = extractLastAssistantText(messages);
            log.info("{} success: userId={}, threadId={}, reply={}",
                    logPrefix, userId, threadId, excerpt(content));
            return new AgentReply(content, userId, threadId);
        }
        catch (GraphRunnerException e) {
            log.error("{} failed: userId={}, threadId={}, error={}",
                    logPrefix, userId, threadId, e.toString(), e);
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, logPrefix + " execution failed", e);
        }
    }

    private String extractLastAssistantText(List<Message> messages) {
        for (int i = messages.size() - 1; i >= 0; i--) {
            Message message = messages.get(i);
            if (message instanceof AssistantMessage assistantMessage) {
                return assistantMessage.getText();
            }
        }
        return "";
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
