package com.example.agri.vector;

import com.example.agri.service.AiClientService;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.beans.factory.annotation.Value;

import java.util.ArrayList;
import java.util.List;

public class AiEmbeddingModelAdapter implements EmbeddingModel {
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
            float[] vector = embedText(texts.get(i));
            embeddings.add(new Embedding(vector, i));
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
            throw new IllegalStateException("Embedding 模型不可用，无法写入 Milvus");
        }
        float[] result = new float[vector.length];
        for (int i = 0; i < vector.length; i++) {
            result[i] = (float) vector[i];
        }
        return result;
    }
}
