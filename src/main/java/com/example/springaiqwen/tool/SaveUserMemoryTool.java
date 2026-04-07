package com.example.springaiqwen.tool;

import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.store.Store;
import com.alibaba.cloud.ai.graph.store.StoreItem;
import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

@Component
public class SaveUserMemoryTool implements BiFunction<SaveUserMemoryTool.Request, ToolContext, String> {

    private static final Logger log = LoggerFactory.getLogger(SaveUserMemoryTool.class);

    private final Store longTermMemoryStore;

    public SaveUserMemoryTool(Store longTermMemoryStore) {
        this.longTermMemoryStore = longTermMemoryStore;
    }

    @Override
    public String apply(Request request, ToolContext toolContext) {
        if (request == null || request.key() == null || request.key().isBlank()
                || request.value() == null || request.value().isBlank()) {
            return "缺少长期记忆的 key 或 value，无法保存。";
        }

        String userId = resolveUserId(toolContext);
        List<String> namespace = List.of("users", userId, "long_term_memory");
        StoreItem item = StoreItem.of(
                namespace,
                request.key().trim(),
                Map.of(
                        "value", request.value().trim(),
                        "category", request.category() == null ? "general" : request.category().trim(),
                        "userId", userId
                )
        );
        longTermMemoryStore.putItem(item);
        log.info("Tool saveUserMemory invoked: userId={}, key={}, value={}", userId, request.key(), request.value());
        return "已保存长期记忆：key=" + request.key().trim() + "，value=" + request.value().trim();
    }

    private String resolveUserId(ToolContext toolContext) {
        if (toolContext != null && toolContext.getContext() != null) {
            Object configObject = toolContext.getContext().get("config");
            if (configObject instanceof RunnableConfig runnableConfig) {
                return String.valueOf(runnableConfig.metadata("user_id").orElse("1"));
            }
        }
        return "1";
    }

    @JsonClassDescription("保存用户长期记忆的请求")
    public record Request(
            @JsonProperty(value = "key", required = true)
            @JsonPropertyDescription("长期记忆的键，例如 favorite_drink、work_city、pet_name")
            String key,
            @JsonProperty(value = "value", required = true)
            @JsonPropertyDescription("长期记忆的值，例如 coffee、Hangzhou、Milo")
            String value,
            @JsonProperty("category")
            @JsonPropertyDescription("可选分类，例如 preference、profile、plan")
            String category
    ) {
    }
}
