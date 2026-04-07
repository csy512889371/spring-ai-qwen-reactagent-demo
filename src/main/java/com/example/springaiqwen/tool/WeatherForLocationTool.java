package com.example.springaiqwen.tool;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;

@Component
public class WeatherForLocationTool implements BiFunction<WeatherForLocationTool.Request, ToolContext, String> {

    private static final Logger log = LoggerFactory.getLogger(WeatherForLocationTool.class);

    private static final Map<String, String> WEATHER_BY_CITY = Map.of(
            "hangzhou", "杭州当前晴天，23°C，东南风 2 级。",
            "beijing", "北京当前多云，18°C，北风 3 级。",
            "shanghai", "上海当前小雨，21°C，东北风 2 级。",
            "shenzhen", "深圳当前晴转多云，27°C，南风 2 级。",
            "san francisco", "San Francisco is foggy, 16°C, with a light ocean breeze.",
            "florida", "Florida is sunny, 29°C, with a warm sea breeze."
    );

    @Override
    public String apply(Request request, ToolContext toolContext) {
        String city = request == null ? null : request.city();
        if (city == null || city.isBlank()) {
            log.info("Tool getWeatherForLocation invoked without city");
            return "未提供城市，无法查询天气。";
        }

        String normalized = city.trim().toLowerCase(Locale.ROOT);
        String weather = WEATHER_BY_CITY.getOrDefault(
                normalized,
                city + " 当前天气示例：晴到多云，25°C。这里是教学用 mock 数据，你可以替换成真实天气 API。"
        );
        log.info("Tool getWeatherForLocation invoked: city={}, weather={}", city, weather);
        return weather;
    }

    @JsonClassDescription("按城市查询天气的请求")
    public record Request(
            @JsonProperty(value = "city", required = true)
            @JsonPropertyDescription("需要查询天气的城市名称，例如 Hangzhou 或 Shanghai")
            String city
    ) {
    }
}
