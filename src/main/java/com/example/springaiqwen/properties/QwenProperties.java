package com.example.springaiqwen.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.ai.qwen")
public class QwenProperties {

    private String defaultSystemPrompt = "你是一个用于学习 Spring AI 的中文助理。回答尽量清晰、简洁。";

    public String getDefaultSystemPrompt() {
        return defaultSystemPrompt;
    }

    public void setDefaultSystemPrompt(String defaultSystemPrompt) {
        this.defaultSystemPrompt = defaultSystemPrompt;
    }
}
