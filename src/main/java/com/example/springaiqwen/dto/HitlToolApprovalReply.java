package com.example.springaiqwen.dto;

public record HitlToolApprovalReply(
        String toolCallId,
        String toolName,
        String arguments,
        String description
) {
}
