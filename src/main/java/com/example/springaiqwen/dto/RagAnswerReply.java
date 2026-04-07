package com.example.springaiqwen.dto;

import java.util.List;

public record RagAnswerReply(
        String mode,
        String answer,
        List<RagDocumentReply> retrievedDocuments
) {
}
