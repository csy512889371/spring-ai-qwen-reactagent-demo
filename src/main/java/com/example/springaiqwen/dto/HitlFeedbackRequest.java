package com.example.springaiqwen.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record HitlFeedbackRequest(
        @NotBlank(message = "threadId 不能为空")
        String threadId,
        @Valid
        @NotEmpty(message = "feedbacks 不能为空")
        List<HitlFeedbackItemRequest> feedbacks
) {
}
