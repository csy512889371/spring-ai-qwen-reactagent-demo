package com.example.springaiqwen.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

public record StructuredWeatherReply(
        @JsonPropertyDescription("最终识别或推断出的城市名称")
        String city,
        @JsonPropertyDescription("天气摘要")
        String weather,
        @JsonPropertyDescription("给用户的最终回答")
        String answer,
        @JsonPropertyDescription("是否通过位置工具推断出了城市")
        boolean locationInferred,
        @JsonPropertyDescription("本次实际使用到的工具名称列表")
        List<String> usedTools
) {
}
