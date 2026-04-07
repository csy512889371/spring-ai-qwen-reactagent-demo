package com.example.springaiqwen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record HitlFeedbackItemRequest(
        @NotBlank(message = "toolCallId 不能为空")
        String toolCallId,
        @NotNull(message = "approved 不能为空")
        Boolean approved,
        String editedArguments,
        String reason
) {
}
