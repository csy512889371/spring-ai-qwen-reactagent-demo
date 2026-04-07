package com.example.springaiqwen.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.agent")
public class AgentProperties {

    private String name = "qwen_weather_agent";
    private Integer maxModelCalls = 6;
    private String systemPrompt = """
            你是一个用于学习 Spring AI Alibaba ReactAgent 的中文助理。
            当用户询问天气但没有提供城市时，先调用 getUserLocation 获取用户位置。
            然后调用 getWeatherForLocation 获取天气。
            回答要简洁，先给结论，再简单说明用了哪些工具。
            """;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getMaxModelCalls() {
        return maxModelCalls;
    }

    public void setMaxModelCalls(Integer maxModelCalls) {
        this.maxModelCalls = maxModelCalls;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }
}
