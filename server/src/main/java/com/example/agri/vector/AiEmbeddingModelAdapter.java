package com.example.agri.vector;

import com.example.agri.service.AiClientService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.beans.factory.annotation.Value;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class AiEmbeddingModelAdapter implements EmbeddingModel {
    private static final Logger log = LoggerFactory.getLogger(AiEmbeddingModelAdapter.class);
    private static final AtomicBoolean FALLBACK_WARNED = new AtomicBoolean(false);

    private final AiClientService aiClient;
    private final int dimensions;

    public AiEmbeddingModelAdapter(AiClientService aiClient,
                                   @Value("${app.milvus.embedding-dimension:1024}") int dimensions) {
        this.aiClient = aiClient;
        this.dimensions = dimensions;
    }

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<String> texts = request.getInstructions();
        List<Embedding> embeddings = new ArrayList<>();
        for (int i = 0; i < texts.size(); i++) {
            embeddings.add(new Embedding(embedText(texts.get(i)), i));
        }
        return new EmbeddingResponse(embeddings);
    }

    @Override
    public float[] embed(Document document) {
        return embedText(document.getText());
    }

    @Override
    public int dimensions() {
        return dimensions;
    }

    private float[] embedText(String text) {
        double[] vector = aiClient.embed(text);
        if (vector == null || vector.length == 0) {
            warnFallbackOnce();
            return hashEmbed(text);
        }
        return fit(vector);
    }

    private void warnFallbackOnce() {
        if (FALLBACK_WARNED.compareAndSet(false, true)) {
            log.warn("Embedding模型不可用，已回退本地哈希向量：dimensions={}", dimensions);
        }
    }

    private float[] hashEmbed(String text) {
        double[] vector = new double[dimensions];
        if (text == null || text.isBlank()) {
            return toFloat(vector);
        }
        String lower = text.toLowerCase();
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (Character.isWhitespace(c)) {
                continue;
            }
            vector[c % dimensions] += 1.0;
            if (i + 1 < lower.length()) {
                vector[(c + lower.charAt(i + 1)) % dimensions] += 0.5;
            }
        }
        return toFloat(normalize(vector));
    }

    private float[] fit(double[] vector) {
        double[] fitted = new double[dimensions];
        for (int i = 0; i < dimensions; i++) {
            fitted[i] = i < vector.length ? vector[i] : 0;
        }
        return toFloat(normalize(fitted));
    }

    private double[] normalize(double[] vector) {
        double norm = 0;
        for (double value : vector) {
            norm += value * value;
        }
        if (norm > 0) {
            norm = Math.sqrt(norm);
            for (int i = 0; i < vector.length; i++) {
                vector[i] /= norm;
            }
        }
        return vector;
    }

    private float[] toFloat(double[] vector) {
        float[] result = new float[vector.length];
        for (int i = 0; i < vector.length; i++) {
            result[i] = (float) vector[i];
        }
        return result;
    }
}
