package com.example.springaiqwen.dto;

import java.util.List;

public record HitlAgentReply(
        String content,
        String userId,
        String threadId,
        boolean interrupted,
        List<HitlToolApprovalReply> pendingApprovals
) {
}
