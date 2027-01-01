package com.qyy.travellingassistantagent.config;

import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.qyy.travellingassistantagent.rag.reader.MarkdownReader;
import com.qyy.travellingassistantagent.rag.transformer.KeywordEnricher;
import com.qyy.travellingassistantagent.rag.transformer.TokenSplitter;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;
import java.util.List;

@Configuration
public class VectorStoreConfig {
    private final MarkdownReader markdownReader;
    private final TokenSplitter tokenSplitter;

    VectorStoreConfig(MarkdownReader markdownReader,
                      TokenSplitter tokenSplitter) {
        this.markdownReader = markdownReader;
        this.tokenSplitter = tokenSplitter;
    }

    @Bean
    public VectorStore vectorStore(EmbeddingModel dashscopeEmbeddingModel) {
        SimpleVectorStore simpleVectorStore = SimpleVectorStore.builder(dashscopeEmbeddingModel)
                .build();

        File storeFile = new File("data/vector-store.json"); // 项目根目录下
        if (storeFile.exists()) {
            simpleVectorStore.load(storeFile);
            // 建议打日志：从文件加载，跳过 embedding
            return simpleVectorStore;
        }

        List<Document> documents = markdownReader.loadMarkdown();
        if (documents.isEmpty()) {
            throw new IllegalStateException("知识库为空，请检查 classpath:knowledge/*.md");
        }

        List<Document> splitDocuments = tokenSplitter.splitDocuments(documents);
        simpleVectorStore.add(splitDocuments);

        storeFile.getParentFile().mkdirs();
        simpleVectorStore.save(storeFile);

        return simpleVectorStore;
    }
}
