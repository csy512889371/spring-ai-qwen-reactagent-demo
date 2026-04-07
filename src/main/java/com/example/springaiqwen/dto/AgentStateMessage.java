package com.example.springaiqwen.dto;

import java.util.List;

public record AgentStateMessage(
        String type,
        String text,
        List<String> toolCalls,
        List<String> toolResponses
) {
}
