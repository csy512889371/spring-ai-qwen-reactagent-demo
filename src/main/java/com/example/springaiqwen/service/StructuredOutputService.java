package com.example.springaiqwen.service;

import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
import com.example.springaiqwen.dto.AgentChatRequest;
import com.example.springaiqwen.dto.ChatRequest;
import com.example.springaiqwen.dto.SchemaContentReply;
import com.example.springaiqwen.dto.StructuredWeatherReply;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;

@Service
public class StructuredOutputService {

    private static final Logger log = LoggerFactory.getLogger(StructuredOutputService.class);

    private final ReactAgent structuredWeatherAgent;

    private final ReactAgent schemaAgent;

    private final ObjectMapper objectMapper;

    public StructuredOutputService(@Qualifier("structuredWeatherAgent") ReactAgent structuredWeatherAgent,
                                   @Qualifier("schemaAgent") ReactAgent schemaAgent,
                                   ObjectMapper objectMapper) {
        this.structuredWeatherAgent = structuredWeatherAgent;
        this.schemaAgent = schemaAgent;
        this.objectMapper = objectMapper;
    }

    public StructuredWeatherReply structuredWeather(AgentChatRequest request) {
        String userId = isBlank(request.userId()) ? "1" : request.userId();
        String threadId = isBlank(request.threadId()) ? UUID.randomUUID().toString() : request.threadId();

        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId(threadId)
                .addMetadata("user_id", userId)
                .build();

        try {
            String text = structuredWeatherAgent.call(request.message(), runnableConfig).getText();
            log.info("Structured weather raw response: userId={}, threadId={}, payload={}",
                    userId, threadId, excerpt(text));
            return readJson(text, StructuredWeatherReply.class);
        }
        catch (GraphRunnerException e) {
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "Structured weather agent execution failed", e);
        }
    }

    public SchemaContentReply schemaContent(ChatRequest request) {
        try {
            String text = schemaAgent.call(request.message()).getText();
            log.info("Schema agent raw response: payload={}", excerpt(text));
            return readJson(text, SchemaContentReply.class);
        }
        catch (GraphRunnerException e) {
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "Schema agent execution failed", e);
        }
    }

    private <T> T readJson(String text, Class<T> targetType) {
        String json = extractJson(text);
        try {
            return objectMapper.readValue(json, targetType);
        }
        catch (JsonProcessingException e) {
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR,
                    "Model did not return valid JSON for " + targetType.getSimpleName() + ": " + text, e);
        }
    }

    private String extractJson(String text) {
        if (text == null) {
            return "{}";
        }

        String normalized = text.trim();
        if (normalized.startsWith("```")) {
            normalized = normalized.replaceFirst("^```json\\s*", "")
                    .replaceFirst("^```\\s*", "")
                    .replaceFirst("\\s*```$", "")
                    .trim();
        }

        int objectStart = normalized.indexOf('{');
        int objectEnd = normalized.lastIndexOf('}');
        if (objectStart >= 0 && objectEnd > objectStart) {
            return normalized.substring(objectStart, objectEnd + 1);
        }
        return normalized;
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
