package com.example.springaiqwen.config;

import com.example.springaiqwen.properties.ChatModelLoggingProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;
import reactor.core.publisher.Flux;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class ChatModelLoggingBeanPostProcessor implements BeanPostProcessor {

    private static final Logger log = LoggerFactory.getLogger(ChatModelLoggingBeanPostProcessor.class);

    private final ChatModelLoggingProperties properties;

    private final AtomicLong modelCallCounter = new AtomicLong();

    public ChatModelLoggingBeanPostProcessor(ChatModelLoggingProperties properties) {
        this.properties = properties;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (!properties.isEnabled() || !(bean instanceof ChatModel) || Proxy.isProxyClass(bean.getClass())) {
            return bean;
        }

        Class<?>[] interfaces = ClassUtils.getAllInterfacesForClass(bean.getClass());
        if (interfaces.length == 0) {
            return bean;
        }

        InvocationHandler handler = new ChatModelLoggingInvocationHandler(bean, beanName, properties, modelCallCounter);
        return Proxy.newProxyInstance(bean.getClass().getClassLoader(), interfaces, handler);
    }

    private static final class ChatModelLoggingInvocationHandler implements InvocationHandler {

        private final Object delegate;

        private final String beanName;

        private final ChatModelLoggingProperties properties;

        private final AtomicLong counter;

        private final Logger logger;

        private ChatModelLoggingInvocationHandler(Object delegate, String beanName,
                                                  ChatModelLoggingProperties properties,
                                                  AtomicLong counter) {
            this.delegate = delegate;
            this.beanName = beanName;
            this.properties = properties;
            this.counter = counter;
            this.logger = LoggerFactory.getLogger(delegate.getClass());
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getDeclaringClass() == Object.class) {
                return method.invoke(delegate, args);
            }

            if (args == null || args.length != 1 || !(args[0] instanceof Prompt prompt)) {
                return invokeDelegate(method, args);
            }

            if ("call".equals(method.getName())) {
                return logCall(method, args, prompt);
            }
            if ("stream".equals(method.getName())) {
                return logStream(method, args, prompt);
            }

            return invokeDelegate(method, args);
        }

        private Object logCall(Method method, Object[] args, Prompt prompt) throws Throwable {
            long callId = counter.incrementAndGet();
            long start = System.nanoTime();
            logger.info("LLM call #{} start: bean={}, model={}, options={}, tools={}, messages={}",
                    callId, beanName, resolveModel(prompt), summarizeOptions(prompt.getOptions()),
                    summarizeTools(prompt.getOptions()), summarizeMessages(prompt.getInstructions()));
            try {
                Object result = invokeDelegate(method, args);
                if (result instanceof ChatResponse response) {
                    logger.info("LLM call #{} success: durationMs={}, response={}",
                            callId, elapsedMs(start), summarizeResponse(response));
                }
                return result;
            }
            catch (Throwable ex) {
                logger.error("LLM call #{} failed: durationMs={}, error={}",
                        callId, elapsedMs(start), ex.toString(), ex);
                throw ex;
            }
        }

        private Object logStream(Method method, Object[] args, Prompt prompt) throws Throwable {
            long callId = counter.incrementAndGet();
            long start = System.nanoTime();
            logger.info("LLM stream #{} start: bean={}, model={}, options={}, tools={}, messages={}",
                    callId, beanName, resolveModel(prompt), summarizeOptions(prompt.getOptions()),
                    summarizeTools(prompt.getOptions()), summarizeMessages(prompt.getInstructions()));

            Object result = invokeDelegate(method, args);
            if (!(result instanceof Flux<?> flux)) {
                return result;
            }

            AtomicLong chunkCount = new AtomicLong();
            final ChatResponse[] lastResponse = new ChatResponse[1];
            return flux.doOnNext(item -> {
                        chunkCount.incrementAndGet();
                        if (item instanceof ChatResponse response) {
                            lastResponse[0] = response;
                        }
                    })
                    .doOnComplete(() -> logger.info("LLM stream #{} success: durationMs={}, chunks={}, response={}",
                            callId, elapsedMs(start), chunkCount.get(), summarizeResponse(lastResponse[0])))
                    .doOnError(ex -> logger.error("LLM stream #{} failed: durationMs={}, chunks={}, error={}",
                            callId, elapsedMs(start), chunkCount.get(), ex.toString(), ex));
        }

        private Object invokeDelegate(Method method, Object[] args) throws Throwable {
            try {
                return method.invoke(delegate, args);
            }
            catch (InvocationTargetException ex) {
                throw ex.getTargetException();
            }
        }

        private String resolveModel(Prompt prompt) {
            ChatOptions options = prompt.getOptions();
            if (options != null && options.getModel() != null) {
                return options.getModel();
            }

            Object defaultOptions = invokeQuietly(delegate, "getDefaultOptions");
            if (defaultOptions instanceof ChatOptions chatOptions && chatOptions.getModel() != null) {
                return chatOptions.getModel();
            }
            return "<unknown>";
        }

        private String summarizeOptions(ChatOptions options) {
            if (options == null) {
                return "{}";
            }

            List<String> parts = new ArrayList<>();
            parts.add("model=" + nullSafe(options.getModel()));
            parts.add("temperature=" + options.getTemperature());
            parts.add("topP=" + options.getTopP());
            parts.add("topK=" + options.getTopK());
            parts.add("maxTokens=" + options.getMaxTokens());
            parts.add("frequencyPenalty=" + options.getFrequencyPenalty());
            parts.add("presencePenalty=" + options.getPresencePenalty());
            parts.add("stopSequences=" + options.getStopSequences());
            return "{" + String.join(", ", parts) + "}";
        }

        private String summarizeTools(ChatOptions options) {
            if (!(options instanceof ToolCallingChatOptions toolOptions)) {
                return "[]";
            }
            return Objects.toString(toolOptions.getToolNames(), "[]");
        }

        private String summarizeMessages(List<Message> messages) {
            if (messages == null || messages.isEmpty()) {
                return "[]";
            }

            List<String> summaries = new ArrayList<>();
            for (Message message : messages) {
                String type = message.getMessageType() == null ? message.getClass().getSimpleName()
                        : message.getMessageType().name();
                String text = properties.isLogPromptText() ? extractMessageBody(message) : "<disabled>";
                summaries.add(type + "(\"" + excerpt(text) + "\")");
            }
            return summaries.toString();
        }

        private String summarizeResponse(ChatResponse response) {
            if (response == null) {
                return "<empty>";
            }

            Generation generation = response.getResult();
            AssistantMessage output = generation == null ? null : generation.getOutput();
            ChatGenerationMetadata generationMetadata = generation == null ? null : generation.getMetadata();
            ChatResponseMetadata metadata = response.getMetadata();
            Usage usage = metadata == null ? null : metadata.getUsage();

            return "{finishReason=" + (generationMetadata == null ? null : generationMetadata.getFinishReason())
                    + ", id=" + (metadata == null ? null : metadata.getId())
                    + ", model=" + (metadata == null ? null : metadata.getModel())
                    + ", usage=" + summarizeUsage(usage)
                    + ", toolCalls=" + summarizeToolCalls(output)
                    + ", text=\"" + excerpt(properties.isLogResponseText() && output != null ? output.getText() : "<disabled>")
                    + "\"}";
        }

        private String summarizeUsage(Usage usage) {
            if (usage == null) {
                return "{}";
            }
            return "{promptTokens=" + usage.getPromptTokens()
                    + ", completionTokens=" + usage.getCompletionTokens()
                    + ", totalTokens=" + usage.getTotalTokens() + "}";
        }

        private String summarizeToolCalls(AssistantMessage output) {
            if (output == null || output.getToolCalls() == null || output.getToolCalls().isEmpty()) {
                return "[]";
            }

            List<String> summaries = new ArrayList<>();
            for (AssistantMessage.ToolCall toolCall : output.getToolCalls()) {
                summaries.add("{name=" + readField(toolCall, "name")
                        + ", type=" + readField(toolCall, "type")
                        + ", id=" + readField(toolCall, "id")
                        + ", arguments=" + excerpt(Objects.toString(readField(toolCall, "arguments"), "")) + "}");
            }
            return summaries.toString();
        }

        private String extractMessageBody(Object message) {
            Object text = invokeQuietly(message, "getText");
            if (text != null) {
                return text.toString();
            }

            Object responses = invokeQuietly(message, "getResponses");
            if (responses != null) {
                return responses.toString();
            }

            Object contents = invokeQuietly(message, "getContents");
            if (contents != null) {
                return contents.toString();
            }

            return message.toString();
        }

        private Object readField(Object target, String fieldName) {
            try {
                Method accessor = target.getClass().getMethod(fieldName);
                return accessor.invoke(target);
            }
            catch (Exception ignored) {
                try {
                    var field = target.getClass().getDeclaredField(fieldName);
                    field.setAccessible(true);
                    return field.get(target);
                }
                catch (Exception innerIgnored) {
                    return null;
                }
            }
        }

        private Object invokeQuietly(Object target, String methodName) {
            try {
                Method method = target.getClass().getMethod(methodName);
                return method.invoke(target);
            }
            catch (Exception ignored) {
                return null;
            }
        }

        private String excerpt(String text) {
            String source = text == null ? "" : text.replaceAll("\\s+", " ").trim();
            int maxLength = Math.max(32, properties.getMaxTextLength());
            if (source.length() <= maxLength) {
                return source;
            }
            return source.substring(0, maxLength) + "...";
        }

        private long elapsedMs(long start) {
            return Duration.ofNanos(System.nanoTime() - start).toMillis();
        }

        private String nullSafe(Object value) {
            return value == null ? "null" : value.toString();
        }
    }
}
