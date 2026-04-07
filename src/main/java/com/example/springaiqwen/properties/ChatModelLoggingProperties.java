package com.example.springaiqwen.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.observability.chat-model")
public class ChatModelLoggingProperties {

    private boolean enabled = true;

    private boolean logPromptText = true;

    private boolean logResponseText = true;

    private int maxTextLength = 300;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isLogPromptText() {
        return logPromptText;
    }

    public void setLogPromptText(boolean logPromptText) {
        this.logPromptText = logPromptText;
    }

    public boolean isLogResponseText() {
        return logResponseText;
    }

    public void setLogResponseText(boolean logResponseText) {
        this.logResponseText = logResponseText;
    }

    public int getMaxTextLength() {
        return maxTextLength;
    }

    public void setMaxTextLength(int maxTextLength) {
        this.maxTextLength = maxTextLength;
    }
}
