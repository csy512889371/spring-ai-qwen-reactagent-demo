package com.example.springaiqwen.dto;

public record RagDocumentReply(
        String title,
        String source,
        Double score,
        String snippet
) {
}
