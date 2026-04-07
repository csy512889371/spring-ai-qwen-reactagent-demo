package com.example.springaiqwen.dto;

import java.util.List;

public record AgentMemoryReply(
        String threadId,
        int checkpointCount,
        List<AgentMemoryCheckpointReply> checkpoints
) {
}
