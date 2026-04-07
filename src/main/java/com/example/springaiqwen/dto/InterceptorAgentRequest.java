package com.example.springaiqwen.dto;

import jakarta.validation.constraints.NotBlank;

public record InterceptorAgentRequest(
        @NotBlank(message = "message 不能为空")
        String message,
        String userId,
        String threadId,
        String userRole
) {
}
