package com.example.springaiqwen.service;

import com.example.springaiqwen.dto.ChatReply;
import com.example.springaiqwen.dto.ChatRequest;
import com.example.springaiqwen.properties.QwenProperties;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class SimpleChatService {

    private final ChatClient chatClient;
    private final QwenProperties qwenProperties;

    public SimpleChatService(ChatClient chatClient, QwenProperties qwenProperties) {
        this.chatClient = chatClient;
        this.qwenProperties = qwenProperties;
    }

    public ChatReply chat(ChatRequest request) {
        String systemPrompt = firstNonBlank(request.systemPrompt(), qwenProperties.getDefaultSystemPrompt());

        String content = chatClient.prompt()
                .system(systemPrompt)
                .user(request.message())
                .call()
                .content();

        return new ChatReply(content);
    }

    private String firstNonBlank(String current, String fallback) {
        return current == null || current.isBlank() ? fallback : current;
    }
}
