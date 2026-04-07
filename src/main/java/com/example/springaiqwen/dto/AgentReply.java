package com.example.springaiqwen.dto;

public record AgentReply(
        String content,
        String userId,
        String threadId
) {
}
