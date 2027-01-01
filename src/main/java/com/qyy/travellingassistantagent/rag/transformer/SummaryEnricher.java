package com.qyy.travellingassistantagent.rag.transformer;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.SummaryMetadataEnricher;
import org.springframework.ai.transformer.SummaryMetadataEnricher.SummaryType;
import org.springframework.stereotype.Component;
import java.util.List;


@Component
public class SummaryEnricher {
    private final SummaryMetadataEnricher enricher;

    public SummaryEnricher(ChatModel chatModel) {
        this.enricher = new SummaryMetadataEnricher(chatModel, List.of(SummaryType.CURRENT));
    }

    List<Document> enrichDocuments(List<Document> documents) {
        return this.enricher.apply(documents);
    }
}
