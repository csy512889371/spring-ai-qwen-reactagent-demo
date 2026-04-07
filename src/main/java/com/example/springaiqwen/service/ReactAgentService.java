package com.example.springaiqwen.service;

import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.NodeOutput;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.action.InterruptionMetadata;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
import com.alibaba.cloud.ai.graph.store.Store;
import com.alibaba.cloud.ai.graph.store.StoreItem;
import com.alibaba.cloud.ai.graph.store.StoreSearchRequest;
import com.alibaba.cloud.ai.graph.store.StoreSearchResult;
import com.alibaba.cloud.ai.graph.skills.registry.SkillRegistry;
import com.example.springaiqwen.dto.AgentChatRequest;
import com.example.springaiqwen.dto.AgentInvokeReply;
import com.example.springaiqwen.dto.AgentInvokeStats;
import com.example.springaiqwen.dto.AgentReply;
import com.example.springaiqwen.dto.AgentStateMessage;
import com.example.springaiqwen.dto.HitlAgentReply;
import com.example.springaiqwen.dto.HitlFeedbackItemRequest;
import com.example.springaiqwen.dto.HitlFeedbackRequest;
import com.example.springaiqwen.dto.HitlToolApprovalReply;
import com.example.springaiqwen.dto.InterceptorAgentRequest;
import com.example.springaiqwen.dto.LongTermMemoryItemReply;
import com.example.springaiqwen.dto.LongTermMemoryReply;
import com.example.springaiqwen.dto.SkillInfoReply;
import com.example.springaiqwen.dto.UserPreferenceReply;
import com.example.springaiqwen.hook.UserPreferenceLearningHook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;

@Service
public class ReactAgentService {

    private static final Logger log = LoggerFactory.getLogger(ReactAgentService.class);

    private final ReactAgent reactAgent;
    private final ReactAgent hookDemoAgent;
    private final ReactAgent interceptorDemoAgent;
    private final ReactAgent hitlDemoAgent;
    private final ReactAgent longTermMemoryAgent;
    private final ReactAgent preferenceLearningAgent;
    private final ReactAgent skillsDemoAgent;
    private final Store longTermMemoryStore;
    private final SkillRegistry skillRegistry;
    private final UserPreferenceLearningHook userPreferenceLearningHook;
    private final Map<String, InterruptionMetadata> hitlInterruptions = new ConcurrentHashMap<>();

    public ReactAgentService(@Qualifier("reactAgent") ReactAgent reactAgent,
                             @Qualifier("hookDemoAgent") ReactAgent hookDemoAgent,
                             @Qualifier("interceptorDemoAgent") ReactAgent interceptorDemoAgent,
                             @Qualifier("hitlDemoAgent") ReactAgent hitlDemoAgent,
                             @Qualifier("longTermMemoryAgent") ReactAgent longTermMemoryAgent,
                             @Qualifier("preferenceLearningAgent") ReactAgent preferenceLearningAgent,
                             @Qualifier("skillsDemoAgent") ReactAgent skillsDemoAgent,
                             @Qualifier("longTermMemoryStore") Store longTermMemoryStore,
                             SkillRegistry skillRegistry,
                             UserPreferenceLearningHook userPreferenceLearningHook) {
        this.reactAgent = reactAgent;
        this.hookDemoAgent = hookDemoAgent;
        this.interceptorDemoAgent = interceptorDemoAgent;
        this.hitlDemoAgent = hitlDemoAgent;
        this.longTermMemoryAgent = longTermMemoryAgent;
        this.preferenceLearningAgent = preferenceLearningAgent;
        this.skillsDemoAgent = skillsDemoAgent;
        this.longTermMemoryStore = longTermMemoryStore;
        this.skillRegistry = skillRegistry;
        this.userPreferenceLearningHook = userPreferenceLearningHook;
    }

    public AgentReply chat(AgentChatRequest request) {
        String userId = isBlank(request.userId()) ? "1" : request.userId();
        String threadId = isBlank(request.threadId()) ? UUID.randomUUID().toString() : request.threadId();

        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId(threadId)
                .addMetadata("user_id", userId)
                .build();

        try {
            log.info("ReactAgent request start: userId={}, threadId={}, message={}",
                    userId, threadId, excerpt(request.message()));
            AssistantMessage response = reactAgent.call(request.message(), runnableConfig);
            log.info("ReactAgent request success: userId={}, threadId={}, reply={}",
                    userId, threadId, excerpt(response.getText()));
            return new AgentReply(response.getText(), userId, threadId);
        }
        catch (GraphRunnerException e) {
            log.error("ReactAgent request failed: userId={}, threadId={}, error={}",
                    userId, threadId, e.toString(), e);
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "ReactAgent execution failed", e);
        }
    }

    public AgentInvokeReply invoke(AgentChatRequest request) {
        String userId = isBlank(request.userId()) ? "1" : request.userId();
        String threadId = isBlank(request.threadId()) ? UUID.randomUUID().toString() : request.threadId();

        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId(threadId)
                .addMetadata("user_id", userId)
                .build();

        try {
            log.info("ReactAgent invoke start: userId={}, threadId={}, message={}",
                    userId, threadId, excerpt(request.message()));

            Optional<OverAllState> result = reactAgent.invoke(
                    Map.of("messages", new UserMessage(request.message())),
                    runnableConfig
            );

            OverAllState state = result.orElseThrow(() ->
                    new ResponseStatusException(INTERNAL_SERVER_ERROR, "ReactAgent invoke returned empty state"));

            List<Message> messages = state.value("messages", List.class)
                    .map(value -> (List<Message>) value)
                    .orElse(List.of());

            String content = messages.isEmpty() ? "" : extractLastAssistantText(messages);
            Map<String, Object> store = extractStateMap(state);

            log.info("ReactAgent invoke success: userId={}, threadId={}, stateKeys={}",
                    userId, threadId, store.keySet());

            return new AgentInvokeReply(
                    content,
                    userId,
                    threadId,
                    buildStats(messages),
                    new ArrayList<>(store.keySet()),
                    summarizeState(store),
                    summarizeMessages(messages)
            );
        }
        catch (GraphRunnerException e) {
            log.error("ReactAgent invoke failed: userId={}, threadId={}, error={}",
                    userId, threadId, e.toString(), e);
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "ReactAgent invoke failed", e);
        }
    }

    public AgentReply hookDemoChat(AgentChatRequest request) {
        return executeChat(hookDemoAgent, request, "ReactAgent hook demo");
    }

    public AgentReply interceptorDemoChat(InterceptorAgentRequest request) {
        String userId = isBlank(request.userId()) ? "1" : request.userId();
        String threadId = isBlank(request.threadId()) ? UUID.randomUUID().toString() : request.threadId();
        String userRole = isBlank(request.userRole()) ? "default" : request.userRole();

        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId(threadId)
                .addMetadata("user_id", userId)
                .addMetadata("user_role", userRole)
                .build();

        try {
            log.info("ReactAgent interceptor demo start: userId={}, threadId={}, userRole={}, message={}",
                    userId, threadId, userRole, excerpt(request.message()));
            AssistantMessage response = interceptorDemoAgent.call(request.message(), runnableConfig);
            log.info("ReactAgent interceptor demo success: userId={}, threadId={}, userRole={}, reply={}",
                    userId, threadId, userRole, excerpt(response.getText()));
            return new AgentReply(response.getText(), userId, threadId);
        }
        catch (GraphRunnerException e) {
            log.error("ReactAgent interceptor demo failed: userId={}, threadId={}, userRole={}, error={}",
                    userId, threadId, userRole, e.toString(), e);
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "ReactAgent interceptor demo failed", e);
        }
    }

    public HitlAgentReply hitlDemoStart(AgentChatRequest request) {
        String userId = isBlank(request.userId()) ? "1" : request.userId();
        String threadId = isBlank(request.threadId()) ? UUID.randomUUID().toString() : request.threadId();

        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId(threadId)
                .addMetadata("user_id", userId)
                .build();

        try {
            log.info("ReactAgent HITL demo start: userId={}, threadId={}, message={}",
                    userId, threadId, excerpt(request.message()));
            NodeOutput output = hitlDemoAgent.invokeAndGetOutput(request.message(), runnableConfig)
                    .orElseThrow(() -> new ResponseStatusException(INTERNAL_SERVER_ERROR, "HITL demo returned empty output"));

            if (output instanceof InterruptionMetadata interruptionMetadata) {
                hitlInterruptions.put(threadId, interruptionMetadata);
                return new HitlAgentReply(
                        "检测到敏感工具调用，等待人工审批后继续执行。",
                        userId,
                        threadId,
                        true,
                        interruptionMetadata.toolFeedbacks().stream()
                                .map(toolFeedback -> new HitlToolApprovalReply(
                                        toolFeedback.getId(),
                                        toolFeedback.getName(),
                                        toolFeedback.getArguments(),
                                        toolFeedback.getDescription()))
                                .toList()
                );
            }

            return new HitlAgentReply(
                    extractAssistantFromNodeOutput(output),
                    userId,
                    threadId,
                    false,
                    List.of()
            );
        }
        catch (GraphRunnerException e) {
            log.error("ReactAgent HITL demo start failed: userId={}, threadId={}, error={}",
                    userId, threadId, e.toString(), e);
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "ReactAgent HITL demo start failed", e);
        }
    }

    public HitlAgentReply hitlDemoFeedback(HitlFeedbackRequest request) {
        InterruptionMetadata metadata = hitlInterruptions.get(request.threadId());
        if (metadata == null) {
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "No pending HITL interruption found for threadId=" + request.threadId());
        }

        if (metadata.toolFeedbacks().size() != request.feedbacks().size()) {
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "Feedback size does not match pending approvals");
        }

        InterruptionMetadata.Builder builder = InterruptionMetadata.builder()
                .nodeId(metadata.node())
                .state(metadata.state());

        for (int i = 0; i < request.feedbacks().size(); i++) {
            HitlFeedbackItemRequest item = request.feedbacks().get(i);
            InterruptionMetadata.ToolFeedback original = metadata.toolFeedbacks().get(i);
            InterruptionMetadata.ToolFeedback.Builder feedbackBuilder = InterruptionMetadata.ToolFeedback.builder(original);

            if (!original.getId().equals(item.toolCallId())) {
                throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "toolCallId does not match pending approval order");
            }

            if (item.approved()) {
                feedbackBuilder.result(InterruptionMetadata.ToolFeedback.FeedbackResult.APPROVED);
            }
            else if (!isBlank(item.editedArguments())) {
                feedbackBuilder.result(InterruptionMetadata.ToolFeedback.FeedbackResult.EDITED)
                        .arguments(item.editedArguments())
                        .description(isBlank(item.reason()) ? "人工修改了参数" : item.reason());
            }
            else {
                feedbackBuilder.result(InterruptionMetadata.ToolFeedback.FeedbackResult.REJECTED)
                        .description(isBlank(item.reason()) ? "人工拒绝执行" : item.reason());
            }

            builder.addToolFeedback(feedbackBuilder.build());
        }

        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId(request.threadId())
                .addMetadata(RunnableConfig.HUMAN_FEEDBACK_METADATA_KEY, builder.build())
                .build();

        try {
            log.info("ReactAgent HITL demo resume: threadId={}, feedbackCount={}",
                    request.threadId(), request.feedbacks().size());
            NodeOutput output = hitlDemoAgent.invokeAndGetOutput("", runnableConfig)
                    .orElseThrow(() -> new ResponseStatusException(INTERNAL_SERVER_ERROR, "HITL resume returned empty output"));
            hitlInterruptions.remove(request.threadId());
            return new HitlAgentReply(
                    extractAssistantFromNodeOutput(output),
                    "1",
                    request.threadId(),
                    false,
                    List.of()
            );
        }
        catch (GraphRunnerException e) {
            log.error("ReactAgent HITL demo resume failed: threadId={}, error={}",
                    request.threadId(), e.toString(), e);
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "ReactAgent HITL demo resume failed", e);
        }
    }

    public AgentReply longTermMemoryChat(AgentChatRequest request) {
        return executeChat(longTermMemoryAgent, request, "ReactAgent long-term memory demo");
    }

    public LongTermMemoryReply listLongTermMemory(String userId) {
        String resolvedUserId = isBlank(userId) ? "1" : userId;
        StoreSearchRequest searchRequest = StoreSearchRequest.builder()
                .namespace("users", resolvedUserId, "long_term_memory")
                .sortFields(List.of("updatedAt", "key"))
                .ascending(false)
                .limit(100)
                .build();
        StoreSearchResult result = longTermMemoryStore.searchItems(searchRequest);
        List<LongTermMemoryItemReply> items = result.getItems().stream()
                .map(this::toLongTermMemoryItemReply)
                .toList();
        return new LongTermMemoryReply(resolvedUserId, result.getTotalCount(), items);
    }

    public AgentReply preferenceLearningChat(AgentChatRequest request) {
        return executeChat(preferenceLearningAgent, request, "ReactAgent preference learning demo");
    }

    public UserPreferenceReply listUserPreferences(String userId) {
        String resolvedUserId = isBlank(userId) ? "1" : userId;
        return new UserPreferenceReply(resolvedUserId, userPreferenceLearningHook.getPreferences(resolvedUserId));
    }

    public AgentReply skillsDemoChat(AgentChatRequest request) {
        return executeChat(skillsDemoAgent, request, "ReactAgent skills demo");
    }

    public List<SkillInfoReply> listSkills() {
        return skillRegistry.listAll().stream()
                .map(skill -> new SkillInfoReply(
                        skill.getName(),
                        skill.getDescription(),
                        skill.getSource(),
                        skill.getSkillPath()
                ))
                .toList();
    }

    private AgentReply executeChat(ReactAgent agent, AgentChatRequest request, String logPrefix) {
        String userId = isBlank(request.userId()) ? "1" : request.userId();
        String threadId = isBlank(request.threadId()) ? UUID.randomUUID().toString() : request.threadId();

        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId(threadId)
                .addMetadata("user_id", userId)
                .build();

        try {
            log.info("{} request start: userId={}, threadId={}, message={}",
                    logPrefix, userId, threadId, excerpt(request.message()));
            AssistantMessage response = agent.call(request.message(), runnableConfig);
            log.info("{} request success: userId={}, threadId={}, reply={}",
                    logPrefix, userId, threadId, excerpt(response.getText()));
            return new AgentReply(response.getText(), userId, threadId);
        }
        catch (GraphRunnerException e) {
            log.error("{} request failed: userId={}, threadId={}, error={}",
                    logPrefix, userId, threadId, e.toString(), e);
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, logPrefix + " execution failed", e);
        }
    }

    @SuppressWarnings("unchecked")
    private String extractAssistantFromNodeOutput(NodeOutput output) {
        Object messagesValue = output.state().value("messages").orElse(List.of());
        if (messagesValue instanceof List<?> rawMessages) {
            List<Message> messages = (List<Message>) rawMessages;
            return extractLastAssistantText(messages);
        }
        return "";
    }

    private LongTermMemoryItemReply toLongTermMemoryItemReply(StoreItem item) {
        Object value = item.getValue().get("value");
        return new LongTermMemoryItemReply(
                item.getKey(),
                value == null ? "" : String.valueOf(value),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> extractStateMap(OverAllState state) {
        try {
            Method method = state.getClass().getMethod("getStore");
            Object store = method.invoke(state);
            if (store != null) {
                for (Method storeMethod : store.getClass().getMethods()) {
                    if (Map.class.isAssignableFrom(storeMethod.getReturnType())
                            && storeMethod.getParameterCount() == 0) {
                        Object value = storeMethod.invoke(store);
                        if (value instanceof Map<?, ?> map) {
                            return (Map<String, Object>) map;
                        }
                    }
                }

                for (Field field : store.getClass().getDeclaredFields()) {
                    if (Map.class.isAssignableFrom(field.getType())) {
                        field.setAccessible(true);
                        Object value = field.get(store);
                        if (value instanceof Map<?, ?> map) {
                            return (Map<String, Object>) map;
                        }
                    }
                }
            }
        }
        catch (Exception ignored) {
        }

        Map<String, Object> fallback = new LinkedHashMap<>();
        fallback.put("messages", state.value("messages").orElse(List.of()));
        return fallback;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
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

    private Map<String, String> summarizeState(Map<String, Object> store) {
        Map<String, String> summary = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : store.entrySet()) {
            if ("messages".equals(entry.getKey())) {
                summary.put(entry.getKey(), "List<Message>(" + messageCount(entry.getValue()) + ")");
                continue;
            }
            summary.put(entry.getKey(), summarizeValue(entry.getValue()));
        }
        return summary;
    }

    private int messageCount(Object value) {
        if (value instanceof List<?> list) {
            return list.size();
        }
        return 0;
    }

    private String summarizeValue(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof String text) {
            return excerpt(text);
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof List<?> list) {
            return "List(size=" + list.size() + ")";
        }
        if (value instanceof Map<?, ?> map) {
            return "Map(keys=" + map.keySet() + ")";
        }
        return value.getClass().getSimpleName() + "(" + excerpt(value.toString()) + ")";
    }

    private List<AgentStateMessage> summarizeMessages(List<Message> messages) {
        List<AgentStateMessage> result = new ArrayList<>();
        for (Message message : messages) {
            if (message instanceof UserMessage userMessage) {
                result.add(new AgentStateMessage("USER", excerpt(userMessage.getText()), List.of(), List.of()));
                continue;
            }
            if (message instanceof AssistantMessage assistantMessage) {
                List<String> toolCalls = assistantMessage.getToolCalls() == null
                        ? List.of()
                        : assistantMessage.getToolCalls().stream()
                        .map(toolCall -> toolCall.name() + "(" + excerpt(toolCall.arguments()) + ")")
                        .toList();
                result.add(new AgentStateMessage("ASSISTANT", excerpt(assistantMessage.getText()), toolCalls, List.of()));
                continue;
            }
            if (message instanceof ToolResponseMessage toolResponseMessage) {
                List<String> toolResponses = toolResponseMessage.getResponses() == null
                        ? List.of()
                        : toolResponseMessage.getResponses().stream()
                        .map(response -> response.name() + "(" + excerpt(response.responseData()) + ")")
                        .toList();
                result.add(new AgentStateMessage("TOOL", "", List.of(), toolResponses));
                continue;
            }
            result.add(new AgentStateMessage(
                    message.getMessageType() == null ? message.getClass().getSimpleName() : message.getMessageType().name(),
                    excerpt(message.toString()),
                    List.of(),
                    List.of()
            ));
        }
        return result;
    }

    private AgentInvokeStats buildStats(List<Message> messages) {
        int userMessages = 0;
        int assistantMessages = 0;
        int toolMessages = 0;
        int toolCallCount = 0;
        int toolResponseCount = 0;

        for (Message message : messages) {
            if (message instanceof UserMessage) {
                userMessages++;
                continue;
            }
            if (message instanceof AssistantMessage assistantMessage) {
                assistantMessages++;
                toolCallCount += assistantMessage.getToolCalls() == null ? 0 : assistantMessage.getToolCalls().size();
                continue;
            }
            if (message instanceof ToolResponseMessage toolResponseMessage) {
                toolMessages++;
                toolResponseCount += toolResponseMessage.getResponses() == null ? 0 : toolResponseMessage.getResponses().size();
            }
        }

        return new AgentInvokeStats(
                messages.size(),
                userMessages,
                assistantMessages,
                toolMessages,
                toolCallCount,
                toolResponseCount
        );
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
