package com.example.springaiqwen.dto;

import java.util.List;

public record StudyPlanToolOutput(
        String topic,
        String level,
        Integer days,
        List<String> phases,
        List<String> practiceTasks,
        String nextStep
) {
}
