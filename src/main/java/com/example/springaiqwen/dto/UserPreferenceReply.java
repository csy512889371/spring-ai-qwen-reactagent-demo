package com.example.springaiqwen.dto;

import java.util.List;

public record UserPreferenceReply(
        String userId,
        List<String> preferences
) {
}
