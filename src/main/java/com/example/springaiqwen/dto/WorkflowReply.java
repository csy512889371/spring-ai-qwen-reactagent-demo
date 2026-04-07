package com.example.springaiqwen.dto;

import java.util.Map;

public record WorkflowReply(
        String category,
        String analysis,
        String draft,
        String finalAnswer,
        Map<String, String> stateSummary
) {
}
