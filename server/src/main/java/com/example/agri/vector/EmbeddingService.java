package com.example.agri.vector;

import com.example.agri.service.AiClientService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class EmbeddingService {
    public static final int DIM = 64;
    private static final Logger log = LoggerFactory.getLogger(EmbeddingService.class);

    private final AiClientService aiClient;

    public EmbeddingService(AiClientService aiClient) {
        this.aiClient = aiClient;
    }

    public double[] embed(String text) {
        if (aiClient.enabled()) {
            double[] remote = aiClient.embed(text);
            if (remote != null && remote.length > 0) {
                return normalize(remote);
            }
            log.warn("远程Embedding不可用，已回退本地哈希向量");
        }
        return hashEmbed(text);
    }

    private double[] hashEmbed(String text) {
        double[] vector = new double[DIM];
        if (text == null || text.isBlank()) {
            return vector;
        }
        String lower = text.toLowerCase();
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (Character.isWhitespace(c)) {
                continue;
            }
            vector[c % DIM] += 1.0;
            if (i + 1 < lower.length()) {
                vector[(c + lower.charAt(i + 1)) % DIM] += 0.5;
            }
        }
        return normalize(vector);
    }

    private double[] normalize(double[] vector) {
        double norm = 0;
        for (double v : vector) {
            norm += v * v;
        }
        if (norm > 0) {
            norm = Math.sqrt(norm);
            for (int i = 0; i < vector.length; i++) {
                vector[i] /= norm;
            }
        }
        return vector;
    }

    public double cosine(double[] a, double[] b) {
        if (a == null || b == null || a.length != b.length) {
            return 0;
        }
        double dot = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
        }
        return dot;
    }
}
