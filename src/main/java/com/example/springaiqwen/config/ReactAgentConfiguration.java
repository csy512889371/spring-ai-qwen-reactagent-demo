package com.example.springaiqwen.config;

import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.agent.hook.modelcalllimit.ModelCallLimitHook;
import com.alibaba.cloud.ai.graph.agent.hook.hip.HumanInTheLoopHook;
import com.alibaba.cloud.ai.graph.agent.hook.skills.SkillsAgentHook;
import com.alibaba.cloud.ai.graph.agent.hook.toolcalllimit.ToolCallLimitHook;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.store.Store;
import com.alibaba.cloud.ai.graph.store.stores.MemoryStore;
import com.alibaba.cloud.ai.graph.skills.registry.SkillRegistry;
import com.alibaba.cloud.ai.graph.skills.registry.classpath.ClasspathSkillRegistry;
import com.example.springaiqwen.dto.StructuredWeatherReply;
import com.example.springaiqwen.hook.FinalAnswerDecorationHook;
import com.example.springaiqwen.hook.UserPreferenceLearningHook;
import com.example.springaiqwen.interceptor.RoleAwareModelInterceptor;
import com.example.springaiqwen.interceptor.ToolTracingInterceptor;
import com.example.springaiqwen.tool.GetUserMemoryTool;
import com.example.springaiqwen.properties.AgentProperties;
import com.example.springaiqwen.tool.NotificationTool;
import com.example.springaiqwen.tool.SaveUserMemoryTool;
import com.example.springaiqwen.tool.UserLocationTool;
import com.example.springaiqwen.tool.WeatherForLocationTool;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ReactAgentConfiguration {

    @Bean
    public MemorySaver memorySaver() {
        return new MemorySaver();
    }

    @Bean
    public Store longTermMemoryStore() {
        return new MemoryStore();
    }

    @Bean
    public SkillRegistry skillRegistry() {
        return ClasspathSkillRegistry.builder()
                .classpathPath("skills")
                .basePath("/tmp/spring-ai-qwen-reactagent-demo-skills")
                .autoLoad(true)
                .build();
    }

    @Bean
    public SkillsAgentHook skillsAgentHook(SkillRegistry skillRegistry) {
        return SkillsAgentHook.builder()
                .skillRegistry(skillRegistry)
                .autoReload(false)
                .build();
    }

    @Bean
    public ToolCallback getWeatherForLocation(WeatherForLocationTool weatherForLocationTool) {
        return FunctionToolCallback.builder("getWeatherForLocation", weatherForLocationTool)
                .description("根据城市名称查询天气。调用时必须提供 city 字段。")
                .inputType(WeatherForLocationTool.Request.class)
                .build();
    }

    @Bean
    public ToolCallback getUserLocation(UserLocationTool userLocationTool) {
        return FunctionToolCallback.builder("getUserLocation", userLocationTool)
                .description("根据当前用户上下文推断用户所在城市。调用时必须提供 query 字段。")
                .inputType(UserLocationTool.Request.class)
                .build();
    }

    @Bean
    public ToolCallback sendNotification(NotificationTool notificationTool) {
        return FunctionToolCallback.builder("sendNotification", notificationTool)
                .description("向指定接收人发送通知。调用时必须提供 recipient 和 content 字段。")
                .inputType(NotificationTool.Request.class)
                .build();
    }

    @Bean
    public ToolCallback saveUserMemory(SaveUserMemoryTool saveUserMemoryTool) {
        return FunctionToolCallback.builder("saveUserMemory", saveUserMemoryTool)
                .description("保存用户长期记忆。调用时必须提供 key 和 value 字段，可选 category。")
                .inputType(SaveUserMemoryTool.Request.class)
                .build();
    }

    @Bean
    public ToolCallback getUserMemory(GetUserMemoryTool getUserMemoryTool) {
        return FunctionToolCallback.builder("getUserMemory", getUserMemoryTool)
                .description("查询用户长期记忆。调用时必须提供 key 字段。")
                .inputType(GetUserMemoryTool.Request.class)
                .build();
    }

    @Bean
    public ReactAgent reactAgent(ChatModel chatModel,
                                 AgentProperties agentProperties,
                                 MemorySaver memorySaver,
                                 ToolCallback getWeatherForLocation,
                                 ToolCallback getUserLocation) {
        ModelCallLimitHook modelCallLimitHook = ModelCallLimitHook.builder()
                .runLimit(agentProperties.getMaxModelCalls())
                .exitBehavior(ModelCallLimitHook.ExitBehavior.ERROR)
                .build();

        return ReactAgent.builder()
                .name(agentProperties.getName())
                .model(chatModel)
                .systemPrompt(agentProperties.getSystemPrompt())
                .tools(getUserLocation, getWeatherForLocation)
                .hooks(modelCallLimitHook)
                .saver(memorySaver)
                .build();
    }

    @Bean
    public ReactAgent hookDemoAgent(ChatModel chatModel,
                                    MemorySaver memorySaver,
                                    ToolCallback getWeatherForLocation,
                                    ToolCallback getUserLocation,
                                    FinalAnswerDecorationHook finalAnswerDecorationHook) {
        ToolCallLimitHook toolCallLimitHook = ToolCallLimitHook.builder()
                .runLimit(3)
                .exitBehavior(ToolCallLimitHook.ExitBehavior.ERROR)
                .build();

        return ReactAgent.builder()
                .name("hook_demo_agent")
                .model(chatModel)
                .systemPrompt("""
                        你是一个用于演示 hooks 的中文天气助理。
                        当用户询问天气但没有提供城市时，先调用 getUserLocation 获取用户位置。
                        然后调用 getWeatherForLocation 获取天气。
                        回答时先直接给结论，再简短说明是否调用了工具。
                        """)
                .tools(getUserLocation, getWeatherForLocation)
                .hooks(toolCallLimitHook, finalAnswerDecorationHook)
                .saver(memorySaver)
                .build();
    }

    @Bean
    public ReactAgent interceptorDemoAgent(ChatModel chatModel,
                                           MemorySaver memorySaver,
                                           ToolCallback getWeatherForLocation,
                                           ToolCallback getUserLocation,
                                           RoleAwareModelInterceptor roleAwareModelInterceptor,
                                           ToolTracingInterceptor toolTracingInterceptor) {
        return ReactAgent.builder()
                .name("interceptor_demo_agent")
                .model(chatModel)
                .systemPrompt("""
                        你是一个用于演示 interceptors 的中文天气助理。
                        当用户询问天气但没有提供城市时，先调用 getUserLocation 获取用户位置。
                        然后调用 getWeatherForLocation 获取天气。
                        正常情况下保持自然回答，不要主动提及拦截器，除非 system prompt 另有要求。
                        """)
                .tools(getUserLocation, getWeatherForLocation)
                .interceptors(roleAwareModelInterceptor, toolTracingInterceptor)
                .saver(memorySaver)
                .build();
    }

    @Bean
    public ReactAgent hitlDemoAgent(ChatModel chatModel,
                                    MemorySaver memorySaver,
                                    ToolCallback sendNotification) {
        return ReactAgent.builder()
                .name("hitl_demo_agent")
                .model(chatModel)
                .systemPrompt("""
                        你是一个用于演示 Human-in-the-Loop 的中文助理。
                        当用户要求发送通知、发消息、审批后执行动作时，必须调用 sendNotification 工具。
                        在工具调用前系统会进行人工审批，所以你只需要按要求组织 recipient 和 content。
                        如果用户只是普通提问，不需要调用工具，直接回答即可。
                        """)
                .tools(sendNotification)
                .hooks(HumanInTheLoopHook.builder()
                        .approvalOn("sendNotification", "sendNotification 属于对外发送动作，执行前必须人工审批。")
                        .build())
                .saver(memorySaver)
                .build();
    }

    @Bean
    public ReactAgent longTermMemoryAgent(ChatModel chatModel,
                                          MemorySaver memorySaver,
                                          ToolCallback saveUserMemory,
                                          ToolCallback getUserMemory) {
        return ReactAgent.builder()
                .name("long_term_memory_agent")
                .model(chatModel)
                .systemPrompt("""
                        你是一个用于演示长期记忆和短期记忆区别的中文助理。
                        短期记忆依赖 threadId，会记住当前会话上下文。
                        长期记忆依赖 user_id，会跨 threadId 保存和读取用户信息。
                        当用户明确说“记住”“保存这个偏好”“以后都按这个来”时，调用 saveUserMemory。
                        当用户问“我之前说过什么”“我喜欢什么”“你记得我的偏好吗”时，优先调用 getUserMemory。
                        选择简洁稳定的 key，例如 favorite_drink、work_city、pet_name。
                        回答时先直接给结论，再补一句说明是否使用了长期记忆工具。
                        """)
                .tools(saveUserMemory, getUserMemory)
                .saver(memorySaver)
                .build();
    }

    @Bean
    public ReactAgent preferenceLearningAgent(ChatModel chatModel,
                                              MemorySaver memorySaver,
                                              UserPreferenceLearningHook userPreferenceLearningHook) {
        return ReactAgent.builder()
                .name("preference_learning_agent")
                .model(chatModel)
                .systemPrompt("""
                        你是一个用于演示用户偏好学习的中文助理。
                        你会自动学习用户提到的长期偏好，例如饮料、城市、口味、表达风格、默认选择。
                        当上下文里已经有用户偏好时，请优先遵守这些偏好。
                        如果用户询问你记住了什么，可以直接基于偏好上下文回答。
                        """)
                .hooks(userPreferenceLearningHook)
                .saver(memorySaver)
                .build();
    }

    @Bean
    public ReactAgent skillsDemoAgent(ChatModel chatModel,
                                      MemorySaver memorySaver,
                                      SkillsAgentHook skillsAgentHook) {
        return ReactAgent.builder()
                .name("skills_demo_agent")
                .model(chatModel)
                .systemPrompt("""
                        你是一个用于演示 skills 的中文助理。
                        当用户的问题和某个 skill 的描述高度匹配时，优先使用 skills 机制。
                        如果需要了解 skill 的完整说明，请调用 read_skill 读取对应 skill 内容，再按 skill 里的方法回答。
                        如果用户问题和 skill 无关，就正常回答。
                        """)
                .hooks(skillsAgentHook)
                .saver(memorySaver)
                .build();
    }

    @Bean
    public ReactAgent structuredWeatherAgent(ChatModel chatModel,
                                             MemorySaver memorySaver,
                                             ToolCallback getWeatherForLocation,
                                             ToolCallback getUserLocation) {
        return ReactAgent.builder()
                .name("structured_weather_agent")
                .model(chatModel)
                .systemPrompt("""
                        你是一个返回 JSON 的天气助理。
                        当用户没有明确给出城市时，先调用 getUserLocation 获取位置，再调用 getWeatherForLocation 查询天气。
                        最终必须严格按 StructuredWeatherReply 对应的 JSON 结构输出。
                        usedTools 填写本次实际调用过的工具名；如果城市是推断得到的，locationInferred 为 true。
                        """)
                .tools(getUserLocation, getWeatherForLocation)
                .outputType(StructuredWeatherReply.class)
                .saver(memorySaver)
                .build();
    }

    @Bean
    public ReactAgent schemaAgent(ChatModel chatModel, MemorySaver memorySaver) {
        String customSchema = """
                请严格输出 JSON，不要输出 markdown，不要输出额外说明。
                JSON 格式如下：
                {
                  "title": "标题",
                  "content": "正文",
                  "style": "风格"
                }
                """;

        return ReactAgent.builder()
                .name("schema_agent")
                .model(chatModel)
                .systemPrompt("你是一个只输出 JSON 的内容生成助理。")
                .outputSchema(customSchema)
                .saver(memorySaver)
                .build();
    }
}
