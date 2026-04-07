package com.example.springaiqwen.tool;

import com.alibaba.cloud.ai.graph.RunnableConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.stereotype.Component;

import java.util.function.BiFunction;

@Component
public class NotificationTool implements BiFunction<NotificationTool.Request, ToolContext, String> {

    private static final Logger log = LoggerFactory.getLogger(NotificationTool.class);

    @Override
    public String apply(Request request, ToolContext toolContext) {
        String operator = "unknown";
        if (toolContext != null && toolContext.getContext() != null) {
            Object configObject = toolContext.getContext().get("config");
            if (configObject instanceof RunnableConfig runnableConfig) {
                operator = String.valueOf(runnableConfig.metadata("user_id").orElse("unknown"));
            }
        }
        log.info("NotificationTool executed: operator={}, recipient={}, content={}",
                operator, request == null ? null : request.recipient(), request == null ? null : request.content());
        if (request == null) {
            return "未提供通知参数，无法发送。";
        }
        return "已模拟发送通知给 " + request.recipient() + "，内容是：" + request.content();
    }

    public record Request(
            String recipient,
            String content
    ) {
    }
}
