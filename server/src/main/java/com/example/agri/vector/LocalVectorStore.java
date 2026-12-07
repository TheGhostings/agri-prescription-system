package com.example.agri.vector;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class LocalVectorStore implements VectorStorePort {
    private record Record(String id, String text, double[] vector, Map<String, Object> metadata) {
    }

    private final List<Record> records = new CopyOnWriteArrayList<>();
    private final EmbeddingService embeddingService;

    public LocalVectorStore(EmbeddingService embeddingService) {
        this.embeddingService = embeddingService;
    }

    @Override
    public void upsert(String id, String text, Map<String, Object> metadata) {
        records.removeIf(r -> r.id().equals(id));
        records.add(new Record(id, text, embeddingService.embed(text), Map.copyOf(metadata)));
    }

    @Override
    public List<VectorHit> search(String query, String crop, int topK) {
        double[] q = embeddingService.embed(query);
        List<VectorHit> hits = new ArrayList<>();
        for (Record r : records) {
            Object metaCrop = r.metadata().get("crop");
            if (!CropMatcher.matches(crop, metaCrop == null ? null : String.valueOf(metaCrop))) {
                continue;
            }
            hits.add(new VectorHit(r.id(), r.text(), embeddingService.cosine(q, r.vector()), r.metadata()));
        }
        return hits.stream()
                .sorted(Comparator.comparingDouble(VectorHit::score).reversed())
                .limit(topK)
                .toList();
    }
}
