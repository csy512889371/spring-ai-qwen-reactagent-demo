package com.example.springaiqwen.tool;

import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.function.BiFunction;

@Component
public class UserLocationTool implements BiFunction<UserLocationTool.Request, ToolContext, String> {

    private static final Logger log = LoggerFactory.getLogger(UserLocationTool.class);

    private static final Map<String, String> LOCATION_BY_USER_ID = Map.of(
            "1", "Hangzhou",
            "2", "Shanghai",
            "3", "Beijing",
            "4", "Shenzhen"
    );

    @Override
    public String apply(Request request, ToolContext toolContext) {
        String userId = "1";
        if (toolContext != null && toolContext.getContext() != null) {
            Object configObject = toolContext.getContext().get("config");
            if (configObject instanceof RunnableConfig runnableConfig) {
                userId = (String) runnableConfig.metadata("user_id").orElse("1");
            }
        }
        String location = LOCATION_BY_USER_ID.getOrDefault(userId, "San Francisco");
        log.info("Tool getUserLocation invoked: userId={}, query={}, location={}",
                userId, request == null ? null : request.query(), location);
        return location;
    }

    @JsonClassDescription("根据当前用户上下文推断位置的请求")
    public record Request(
            @JsonProperty(value = "query", required = true)
            @JsonPropertyDescription("用户原始问题，用于帮助模型理解为何需要推断位置")
            String query
    ) {
    }
}
