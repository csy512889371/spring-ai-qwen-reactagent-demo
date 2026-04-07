package com.example.springaiqwen.hook;

import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.hook.HookPosition;
import com.alibaba.cloud.ai.graph.agent.hook.HookPositions;
import com.alibaba.cloud.ai.graph.agent.hook.messages.AgentCommand;
import com.alibaba.cloud.ai.graph.agent.hook.messages.MessagesModelHook;
import com.alibaba.cloud.ai.graph.agent.hook.messages.UpdatePolicy;
import com.alibaba.cloud.ai.graph.store.Store;
import com.alibaba.cloud.ai.graph.store.StoreItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Component
@HookPositions({HookPosition.BEFORE_MODEL, HookPosition.AFTER_MODEL})
public class UserPreferenceLearningHook extends MessagesModelHook {

    private static final Logger log = LoggerFactory.getLogger(UserPreferenceLearningHook.class);
    private static final List<String> PREFERENCE_MARKERS = List.of("我喜欢", "我偏好", "我通常", "以后都", "请默认", "我的习惯");
    private static final String NAMESPACE_SEGMENT = "preferences";
    private static final String STORE_KEY = "user_preferences";

    private final Store longTermMemoryStore;

    public UserPreferenceLearningHook(Store longTermMemoryStore) {
        this.longTermMemoryStore = longTermMemoryStore;
    }

    @Override
    public AgentCommand beforeModel(List<Message> previousMessages, RunnableConfig config) {
        List<String> preferences = loadPreferences(resolveUserId(config));
        if (preferences.isEmpty()) {
            return new AgentCommand(previousMessages, UpdatePolicy.REPLACE);
        }

        List<Message> updatedMessages = new ArrayList<>();
        updatedMessages.add(new SystemMessage(
                "已学习到该用户的长期偏好：" + String.join("；", preferences) + "。回答时优先遵守这些偏好。"));
        updatedMessages.addAll(previousMessages);
        return new AgentCommand(updatedMessages, UpdatePolicy.REPLACE);
    }

    @Override
    public AgentCommand afterModel(List<Message> previousMessages, RunnableConfig config) {
        String userId = resolveUserId(config);
        Set<String> learnedPreferences = new LinkedHashSet<>(loadPreferences(userId));

        for (Message message : previousMessages) {
            if (message instanceof UserMessage userMessage) {
                String text = normalize(userMessage.getText());
                if (isPreferenceStatement(text)) {
                    learnedPreferences.add(text);
                }
            }
        }

        savePreferences(userId, learnedPreferences);
        return new AgentCommand(previousMessages, UpdatePolicy.REPLACE);
    }

    public List<String> getPreferences(String userId) {
        return loadPreferences(userId);
    }

    private void savePreferences(String userId, Set<String> preferences) {
        if (preferences.isEmpty()) {
            return;
        }
        StoreItem item = StoreItem.of(
                namespace(userId),
                STORE_KEY,
                Map.of(
                        "preferences", new ArrayList<>(preferences),
                        "userId", userId
                )
        );
        longTermMemoryStore.putItem(item);
        log.info("UserPreferenceLearningHook saved preferences: userId={}, count={}", userId, preferences.size());
    }

    @SuppressWarnings("unchecked")
    private List<String> loadPreferences(String userId) {
        Optional<StoreItem> item = longTermMemoryStore.getItem(namespace(userId), STORE_KEY);
        if (item.isEmpty()) {
            return List.of();
        }

        Object value = item.get().getValue().get("preferences");
        if (value instanceof List<?> list) {
            return list.stream()
                    .map(String::valueOf)
                    .filter(text -> !text.isBlank())
                    .toList();
        }
        return List.of();
    }

    private boolean isPreferenceStatement(String text) {
        if (text.isBlank()) {
            return false;
        }
        return PREFERENCE_MARKERS.stream().anyMatch(text::contains);
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("\\s+", " ").trim();
    }

    private String resolveUserId(RunnableConfig config) {
        return String.valueOf(config.metadata("user_id").orElse("1"));
    }

    private List<String> namespace(String userId) {
        return List.of("users", userId, NAMESPACE_SEGMENT);
    }

    @Override
    public String getName() {
        return "UserPreferenceLearning";
    }
}
