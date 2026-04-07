package com.example.springaiqwen.dto;

public record AgentInvokeStats(
        int totalMessages,
        int userMessages,
        int assistantMessages,
        int toolMessages,
        int toolCallCount,
        int toolResponseCount
) {
}
