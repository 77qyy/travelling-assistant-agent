package com.qyy.travellingassistantagent.advisor;


import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.ai.chat.client.advisor.api.*;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class RagRetrievalAdvisor implements CallAroundAdvisor, StreamAroundAdvisor{
    private final VectorStore vectorStore;


    public RagRetrievalAdvisor(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @NotNull
    @Override
    public AdvisedResponse aroundCall(@NotNull AdvisedRequest advisedRequest, CallAroundAdvisorChain chain) {
        return chain.nextAroundCall(augment(advisedRequest));
    }

    @NotNull
    @Override
    public Flux<AdvisedResponse> aroundStream(@NotNull AdvisedRequest advisedRequest, StreamAroundAdvisorChain chain) {
        return chain.nextAroundStream(augment(advisedRequest));
    }

    private AdvisedRequest augment(AdvisedRequest advisedRequest) {
        String userText = advisedRequest.userText();
        if (!StringUtils.hasText(userText)) {
            return advisedRequest;
        }
        List<Document> docs = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(userText)
                        .topK(4)
                        .similarityThreshold(0.6)
                        .build()
        );
        if (CollectionUtils.isEmpty(docs)) {
            log.info("RAG miss, query={}", userText);
            return advisedRequest;
        }
        log.info("RAG hit {} chunks, query={}", docs.size(), userText);
        // 细则在 chat-system；此处只注入资料与问题
        String augmentedUser = """
                【参考资料】
                %s

                【用户问题】
                %s
                """.formatted(formatContext(docs), userText);
        return AdvisedRequest.from(advisedRequest)
                .userText(augmentedUser)
                .build();
    }

    private String formatContext(List<Document> docs) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < docs.size(); i++) {
            Document doc = docs.get(i);
            Map<String, Object> meta = doc.getMetadata();
            String source = meta.getOrDefault("source", meta.getOrDefault("filename", "未知")).toString();
            sb.append("【资料").append(i + 1).append("】来源：").append(source).append("\n");
            sb.append(doc.getText()).append("\n\n");
        }
        return sb.toString().trim();
    }

    @NotNull
    @Override
    public String getName() {
        return RagRetrievalAdvisor.class.getSimpleName();
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
