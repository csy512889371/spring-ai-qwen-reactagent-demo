package com.example.springaiqwen.dto;

import java.util.List;
import java.util.Map;

public record AgentInvokeReply(
        String content,
        String userId,
        String threadId,
        AgentInvokeStats stats,
        List<String> stateKeys,
        Map<String, String> stateSummary,
        List<AgentStateMessage> messages
) {
}
