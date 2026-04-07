package com.example.springaiqwen.dto;

public record LongTermMemoryItemReply(
        String key,
        String value,
        long createdAt,
        long updatedAt
) {
}
