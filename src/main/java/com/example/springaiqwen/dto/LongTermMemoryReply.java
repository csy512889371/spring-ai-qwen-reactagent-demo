package com.example.springaiqwen.dto;

import java.util.List;

public record LongTermMemoryReply(
        String userId,
        long totalCount,
        List<LongTermMemoryItemReply> items
) {
}
