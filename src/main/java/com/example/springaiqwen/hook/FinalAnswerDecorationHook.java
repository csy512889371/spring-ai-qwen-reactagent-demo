package com.example.springaiqwen.hook;

import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.hook.HookPosition;
import com.alibaba.cloud.ai.graph.agent.hook.HookPositions;
import com.alibaba.cloud.ai.graph.agent.hook.messages.AgentCommand;
import com.alibaba.cloud.ai.graph.agent.hook.messages.MessagesModelHook;
import com.alibaba.cloud.ai.graph.agent.hook.messages.UpdatePolicy;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@HookPositions(HookPosition.AFTER_MODEL)
public class FinalAnswerDecorationHook extends MessagesModelHook {

    private static final String HOOK_SUFFIX = "\n\n[Hook示例] 这段补充说明是在模型生成回答之后，由 hook 统一追加的。";

    @Override
    public AgentCommand afterModel(List<Message> previousMessages, RunnableConfig config) {
        if (previousMessages == null || previousMessages.isEmpty()) {
            return new AgentCommand(List.of(), UpdatePolicy.REPLACE);
        }

        List<Message> updatedMessages = new ArrayList<>(previousMessages);
        Message lastMessage = updatedMessages.get(updatedMessages.size() - 1);

        if (lastMessage instanceof AssistantMessage assistantMessage) {
            if (!assistantMessage.hasToolCalls() && assistantMessage.getText() != null
                    && !assistantMessage.getText().contains(HOOK_SUFFIX)) {
                AssistantMessage decoratedMessage = AssistantMessage.builder()
                        .content(assistantMessage.getText() + HOOK_SUFFIX)
                        .properties(assistantMessage.getMetadata())
                        .toolCalls(assistantMessage.getToolCalls())
                        .media(assistantMessage.getMedia())
                        .build();
                updatedMessages.set(updatedMessages.size() - 1, decoratedMessage);
            }
        }

        return new AgentCommand(updatedMessages, UpdatePolicy.REPLACE);
    }

    @Override
    public String getName() {
        return "FinalAnswerDecoration";
    }
}
