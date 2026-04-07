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
import java.util.Optional;
import java.util.function.BiFunction;

@Component
public class GetUserMemoryTool implements BiFunction<GetUserMemoryTool.Request, ToolContext, String> {

    private static final Logger log = LoggerFactory.getLogger(GetUserMemoryTool.class);

    private final Store longTermMemoryStore;

    public GetUserMemoryTool(Store longTermMemoryStore) {
        this.longTermMemoryStore = longTermMemoryStore;
    }

    @Override
    public String apply(Request request, ToolContext toolContext) {
        if (request == null || request.key() == null || request.key().isBlank()) {
            return "缺少长期记忆的 key，无法查询。";
        }

        String userId = resolveUserId(toolContext);
        List<String> namespace = List.of("users", userId, "long_term_memory");
        Optional<StoreItem> item = longTermMemoryStore.getItem(namespace, request.key().trim());
        if (item.isEmpty()) {
            log.info("Tool getUserMemory invoked: userId={}, key={}, found=false", userId, request.key());
            return "未找到 key=" + request.key().trim() + " 的长期记忆。";
        }

        Map<String, Object> value = item.get().getValue();
        String memoryValue = String.valueOf(value.getOrDefault("value", ""));
        log.info("Tool getUserMemory invoked: userId={}, key={}, found=true, value={}",
                userId, request.key(), memoryValue);
        return memoryValue.isBlank()
                ? "找到了长期记忆，但 value 为空。"
                : "key=" + request.key().trim() + " 的长期记忆是：" + memoryValue;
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

    @JsonClassDescription("查询用户长期记忆的请求")
    public record Request(
            @JsonProperty(value = "key", required = true)
            @JsonPropertyDescription("长期记忆的键，例如 favorite_drink、work_city、pet_name")
            String key
    ) {
    }
}
