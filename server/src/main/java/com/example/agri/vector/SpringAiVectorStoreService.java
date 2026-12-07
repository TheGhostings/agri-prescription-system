package com.example.agri.vector;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@Primary
@ConditionalOnProperty(name = "app.vector.backend", havingValue = "milvus")
public class SpringAiVectorStoreService implements VectorStorePort {
    private static final Logger log = LoggerFactory.getLogger(SpringAiVectorStoreService.class);

    private final VectorStore vectorStore;
    private final int topK;

    public SpringAiVectorStoreService(VectorStore vectorStore,
                                      @Value("${app.vector.top-k:5}") int topK) {
        this.vectorStore = vectorStore;
        this.topK = topK;
        log.info("向量库适配器已启用：{}", vectorStore.getClass().getSimpleName());
    }

    @Override
    public void upsert(String id, String text, Map<String, Object> metadata) {
        Document document = Document.builder()
                .id(id)
                .text(text)
                .metadata(metadata)
                .build();
        vectorStore.add(List.of(document));
    }

    @Override
    public List<VectorHit> search(String query, String crop, int limit) {
        List<Document> docs = vectorStore.similaritySearch(SearchRequest.builder()
                .query(query)
                .topK(Math.max(limit, topK))
                .build());
        if (docs == null) {
            return List.of();
        }
        List<VectorHit> hits = new ArrayList<>();
        for (Document doc : docs) {
            Object metaCrop = doc.getMetadata().get("crop");
            if (!CropMatcher.matches(crop, metaCrop == null ? null : String.valueOf(metaCrop))) {
                continue;
            }
            hits.add(new VectorHit(doc.getId(), doc.getText(),
                    doc.getScore() == null ? 0 : doc.getScore(), doc.getMetadata()));
        }
        return hits.stream().limit(limit).toList();
    }
}
