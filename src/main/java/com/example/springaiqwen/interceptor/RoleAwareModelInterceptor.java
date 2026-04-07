package com.example.springaiqwen.interceptor;

import com.alibaba.cloud.ai.graph.agent.interceptor.ModelCallHandler;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelInterceptor;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelRequest;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.stereotype.Component;

@Component
public class RoleAwareModelInterceptor extends ModelInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RoleAwareModelInterceptor.class);

    @Override
    public ModelResponse interceptModel(ModelRequest request, ModelCallHandler handler) {
        String userRole = String.valueOf(request.getContext().getOrDefault("user_role", "default"));
        String originalPrompt = request.getSystemMessage() == null ? "" : request.getSystemMessage().getText();
        String roleInstruction = buildRoleInstruction(userRole);

        ModelRequest updatedRequest = ModelRequest.builder(request)
                .systemMessage(new SystemMessage(originalPrompt + "\n" + roleInstruction))
                .build();

        log.info("ModelInterceptor applied: userRole={}, tools={}", userRole, updatedRequest.getTools());
        return handler.call(updatedRequest);
    }

    private String buildRoleInstruction(String userRole) {
        return switch (userRole) {
            case "beginner" -> """
                    当前用户角色是 beginner。
                    请用更容易理解的口吻回答，尽量少术语。
                    回答最后追加一行：【ModelInterceptor】当前按 beginner 模式回答。
                    """;
            case "expert" -> """
                    当前用户角色是 expert。
                    请用更专业、更紧凑的口吻回答，可以直接使用技术术语。
                    回答最后追加一行：【ModelInterceptor】当前按 expert 模式回答。
                    """;
            default -> """
                    当前用户角色是 default。
                    请保持正常说明风格。
                    回答最后追加一行：【ModelInterceptor】当前按 default 模式回答。
                    """;
        };
    }

    @Override
    public String getName() {
        return "RoleAwareModel";
    }
}
