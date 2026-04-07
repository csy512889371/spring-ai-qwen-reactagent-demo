package com.example.springaiqwen.service;

import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.example.springaiqwen.dto.AgentMemoryCheckpointReply;
import com.example.springaiqwen.dto.AgentMemoryReply;
import org.springframework.stereotype.Service;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AgentMemoryService {

    private final MemorySaver memorySaver;

    public AgentMemoryService(MemorySaver memorySaver) {
        this.memorySaver = memorySaver;
    }

    public AgentMemoryReply history(String threadId) {
        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId(threadId)
                .build();

        Collection<?> checkpoints = listCheckpoints(runnableConfig);
        List<AgentMemoryCheckpointReply> items = new ArrayList<>();
        for (Object checkpoint : checkpoints) {
            items.add(new AgentMemoryCheckpointReply(
                    stringValue(checkpoint, "getId"),
                    stringValue(checkpoint, "getNodeId"),
                    stringValue(checkpoint, "getNextNodeId"),
                    summarizeState(invokeQuietly(checkpoint, "getState"))
            ));
        }

        return new AgentMemoryReply(threadId, items.size(), items);
    }

    @SuppressWarnings("unchecked")
    private Collection<?> listCheckpoints(RunnableConfig runnableConfig) {
        Object result = invokeQuietly(memorySaver, "list", new Class<?>[]{RunnableConfig.class}, new Object[]{runnableConfig});
        if (result instanceof Collection<?> collection) {
            return collection;
        }
        return List.of();
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> summarizeState(Object state) {
        if (state == null) {
            return Map.of();
        }

        Map<String, Object> map = null;
        if (state instanceof Map<?, ?> stateMap) {
            map = (Map<String, Object>) stateMap;
        }
        else {
            Object store = invokeQuietly(state, "getStore");
            if (store instanceof Map<?, ?> storeMap) {
                map = (Map<String, Object>) storeMap;
            }
        }

        if (map == null) {
            return Map.of("state", excerpt(state.toString()));
        }

        Map<String, String> summary = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            Object value = entry.getValue();
            if (value instanceof String text) {
                summary.put(entry.getKey(), excerpt(text));
            }
            else if (value instanceof List<?> list) {
                summary.put(entry.getKey(), "List(size=" + list.size() + ")");
            }
            else if (value instanceof Map<?, ?> nestedMap) {
                summary.put(entry.getKey(), "Map(keys=" + nestedMap.keySet() + ")");
            }
            else if (value == null) {
                summary.put(entry.getKey(), "null");
            }
            else {
                summary.put(entry.getKey(), value.getClass().getSimpleName() + "(" + excerpt(value.toString()) + ")");
            }
        }
        return summary;
    }

    private String stringValue(Object target, String methodName) {
        Object value = invokeQuietly(target, methodName);
        return value == null ? null : value.toString();
    }

    private Object invokeQuietly(Object target, String methodName) {
        return invokeQuietly(target, methodName, new Class<?>[0], new Object[0]);
    }

    private Object invokeQuietly(Object target, String methodName, Class<?>[] parameterTypes, Object[] args) {
        try {
            Method method = target.getClass().getMethod(methodName, parameterTypes);
            return method.invoke(target, args);
        }
        catch (Exception ignored) {
            return null;
        }
    }

    private String excerpt(String text) {
        String normalized = text == null ? "" : text.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= 200) {
            return normalized;
        }
        return normalized.substring(0, 200) + "...";
    }
}
