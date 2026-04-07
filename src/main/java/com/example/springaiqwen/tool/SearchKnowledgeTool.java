package com.example.springaiqwen.tool;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.function.Function;

@Component
public class SearchKnowledgeTool implements Function<SearchKnowledgeTool.Request, String> {

    private static final Logger log = LoggerFactory.getLogger(SearchKnowledgeTool.class);

    private final VectorStore ragVectorStore;

    public SearchKnowledgeTool(VectorStore ragVectorStore) {
        this.ragVectorStore = ragVectorStore;
    }

    @Override
    public String apply(Request request) {
        String query = request == null || request.query() == null ? "" : request.query().trim();
        if (query.isEmpty()) {
            return "知识库检索失败：query 不能为空。";
        }

        List<Document> documents = ragVectorStore.similaritySearch(SearchRequest.builder()
                .query(query)
                .topK(3)
                .similarityThreshold(0.55)
                .build());

        log.info("Knowledge search tool invoked: query={}, hits={}", query, documents == null ? 0 : documents.size());

        if (documents == null || documents.isEmpty()) {
            return "未检索到相关知识。";
        }

        StringJoiner joiner = new StringJoiner("\n\n");
        for (Document document : documents) {
            Map<String, Object> metadata = document.getMetadata() == null ? Map.of() : document.getMetadata();
            String title = String.valueOf(metadata.getOrDefault("title", "未命名片段"));
            String source = String.valueOf(metadata.getOrDefault("source", "unknown"));
            String score = document.getScore() == null ? "n/a" : String.format("%.4f", document.getScore());
            joiner.add("标题: " + title + "\n来源: " + source + "\n相似度: " + score + "\n内容: " + document.getText());
        }
        return joiner.toString();
    }

    public record Request(String query) {
    }
}
