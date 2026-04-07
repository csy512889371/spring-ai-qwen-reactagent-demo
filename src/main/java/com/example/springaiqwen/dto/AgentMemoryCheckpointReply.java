package com.example.springaiqwen.dto;

import java.util.Map;

public record AgentMemoryCheckpointReply(
        String checkpointId,
        String nodeId,
        String nextNodeId,
        Map<String, String> stateSummary
) {
}
