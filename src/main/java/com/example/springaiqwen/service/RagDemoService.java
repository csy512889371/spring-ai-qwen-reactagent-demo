package com.example.springaiqwen.service;

import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
import com.example.springaiqwen.dto.AgentChatRequest;
import com.example.springaiqwen.dto.AgentReply;
import com.example.springaiqwen.dto.RagAnswerReply;
import com.example.springaiqwen.dto.RagDocumentReply;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;

@Service
public class RagDemoService {

    private static final Logger log = LoggerFactory.getLogger(RagDemoService.class);

    private final ChatClient chatClient;
    private final VectorStore ragVectorStore;
    private final ReactAgent ragAgent;

    public RagDemoService(ChatClient chatClient,
                          @Qualifier("ragVectorStore") VectorStore ragVectorStore,
                          @Qualifier("ragAgent") ReactAgent ragAgent) {
        this.chatClient = chatClient;
        this.ragVectorStore = ragVectorStore;
        this.ragAgent = ragAgent;
    }

    @SuppressWarnings("unchecked")
    public RagAnswerReply twoStepRag(AgentChatRequest request) {
        ChatResponse response = chatClient.prompt()
                .system("""
                        你是一个用于演示两步 RAG 的中文助理。
                        你必须优先依据检索到的上下文回答。
                        如果上下文中没有足够信息，请直接说明当前知识库没有明确答案，不要编造。
                        """)
                .advisors(QuestionAnswerAdvisor.builder(ragVectorStore)
                        .searchRequest(SearchRequest.builder()
                                .topK(4)
                                .similarityThreshold(0.55)
                                .build())
                        .build())
                .user(request.message())
                .call()
                .chatResponse();

        List<Document> documents = List.of();
        Object retrieved = response.getMetadata().get(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS);
        if (retrieved instanceof List<?> rawList) {
            documents = (List<Document>) rawList;
        }

        String answer = response.getResult() == null ? "" : response.getResult().getOutput().getText();
        return new RagAnswerReply("two-step-rag", answer, summarize(documents));
    }

    public AgentReply agenticRag(AgentChatRequest request) {
        String userId = isBlank(request.userId()) ? "1" : request.userId();
        String threadId = isBlank(request.threadId()) ? UUID.randomUUID().toString() : request.threadId();

        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId(threadId)
                .addMetadata("user_id", userId)
                .build();

        try {
            log.info("Agentic RAG start: userId={}, threadId={}, message={}",
                    userId, threadId, excerpt(request.message()));
            AssistantMessage response = ragAgent.call(request.message(), runnableConfig);
            log.info("Agentic RAG success: userId={}, threadId={}, reply={}",
                    userId, threadId, excerpt(response.getText()));
            return new AgentReply(response.getText(), userId, threadId);
        }
        catch (GraphRunnerException e) {
            log.error("Agentic RAG failed: userId={}, threadId={}, error={}",
                    userId, threadId, e.toString(), e);
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "Agentic RAG execution failed", e);
        }
    }

    public List<RagDocumentReply> searchPreview(String query) {
        List<Document> documents = ragVectorStore.similaritySearch(SearchRequest.builder()
                .query(query)
                .topK(5)
                .similarityThreshold(0.0)
                .build());
        return summarize(documents);
    }

    private List<RagDocumentReply> summarize(List<Document> documents) {
        if (documents == null || documents.isEmpty()) {
            return List.of();
        }
        return documents.stream()
                .map(document -> {
                    Map<String, Object> metadata = document.getMetadata() == null ? Map.of() : document.getMetadata();
                    String title = String.valueOf(metadata.getOrDefault("title", "未命名片段"));
                    String source = String.valueOf(metadata.getOrDefault("source", "unknown"));
                    String snippet = excerpt(document.getText());
                    return new RagDocumentReply(title, source, document.getScore(), snippet);
                })
                .toList();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String excerpt(String text) {
        if (text == null) {
            return "";
        }
        String normalized = text.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= 180) {
            return normalized;
        }
        return normalized.substring(0, 180) + "...";
    }
}
