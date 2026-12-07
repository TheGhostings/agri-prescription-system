package com.example.agri.service;

import com.example.agri.dto.response.KnowledgeHitVO;
import com.example.agri.dto.response.SearchResponse;
import com.example.agri.entity.KbChunk;
import com.example.agri.entity.KbDocument;
import com.example.agri.store.DataStore;
import com.example.agri.vector.VectorHit;
import com.example.agri.vector.VectorStorePort;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class KnowledgeService {
    private static final Logger log = LoggerFactory.getLogger(KnowledgeService.class);

    private final DataStore dataStore;
    private final VectorStorePort vectorStore;
    private final int topK;
    private final Map<Long, String> keyThresholds = new ConcurrentHashMap<>();

    public KnowledgeService(DataStore dataStore, VectorStorePort vectorStore,
                            @Value("${app.vector.top-k:5}") int topK) {
        this.dataStore = dataStore;
        this.vectorStore = vectorStore;
        this.topK = topK;
    }

    @PostConstruct
    public void ingestAll() {
        List<KbChunk> chunks = new ArrayList<>();
        for (KbDocument doc : dataStore.allDocuments()) {
            keyThresholds.put(doc.getId(), doc.getKeyThreshold() == null ? "" : doc.getKeyThreshold());
            List<String> parts = split(doc.getContent(), 240);
            for (int i = 0; i < parts.size(); i++) {
                String id = "kb-" + doc.getId() + "-" + i;
                KbChunk chunk = new KbChunk();
                chunk.setDocumentId(doc.getId());
                chunk.setChunkNo(i + 1);
                chunk.setContent(parts.get(i));
                chunk.setEmbeddingId(id);
                chunk.setSourceLabel(doc.getDocNo());
                chunk.setDocumentTitle(doc.getTitle());
                chunk.setCrop(doc.getCrop());
                chunk.setDisease(doc.getDisease());
                chunks.add(chunk);
            }
        }
        if (chunks.isEmpty()) {
            log.warn("知识库为空，未执行向量化入库");
            return;
        }

        try {
            int existing = vectorStore.search("农作物病虫害防治", null, chunks.size()).size();
            if (existing >= chunks.size()) {
                log.info("知识库向量已存在，跳过本次入库：documents={}, chunks={}, store={}",
                        dataStore.allDocuments().size(), chunks.size(), vectorStore.getClass().getSimpleName());
                return;
            }
            if (existing > 0) {
                log.warn("知识库向量不完整，本次重新入库：existing={}, expected={}", existing, chunks.size());
            }
        } catch (Exception e) {
            log.warn("检查知识库向量失败，本次重新入库：{}", e.getMessage());
        }

        for (KbChunk chunk : chunks) {
            vectorStore.upsert(chunk.getEmbeddingId(), chunk.getContent(), Map.of(
                    "docNo", chunk.getSourceLabel(),
                    "title", chunk.getDocumentTitle(),
                    "crop", chunk.getCrop() == null ? "" : chunk.getCrop(),
                    "disease", chunk.getDisease() == null ? "" : chunk.getDisease(),
                    "keyThreshold", docKeyThreshold(chunk.getDocumentId())
            ));
        }
        dataStore.saveChunks(chunks);
        log.info("知识库向量化完成：documents={}, chunks={}, store={}",
                dataStore.allDocuments().size(), chunks.size(), vectorStore.getClass().getSimpleName());
    }

    public SearchResponse search(String query, String crop) {
        String q = query == null ? "" : query;
        try {
            List<VectorHit> hits = vectorStore.search(q, crop, topK);
            log.info("向量检索完成：queryLength={}, crop={}, hits={}, store={}",
                    q.length(), crop, hits.size(), vectorStore.getClass().getSimpleName());
            if (!hits.isEmpty()) {
                return new SearchResponse(toVO(hits), false, null);
            }
            return keywordFallback(q, crop);
        } catch (Exception e) {
            log.warn("向量检索异常，回退关键词检索：{}", e.getMessage());
            SearchResponse fallback = keywordFallback(q, crop);
            return new SearchResponse(fallback.hits(), true,
                    "向量检索异常，已回退关键词检索：" + e.getMessage());
        }
    }

    private SearchResponse keywordFallback(String query, String crop) {
        String q = query == null ? "" : query.toLowerCase();
        List<KnowledgeHitVO> hits = new ArrayList<>();
        for (KbDocument doc : dataStore.allDocuments()) {
            if (crop != null && !crop.isBlank() && !crop.equals(doc.getCrop())) {
                continue;
            }
            String content = doc.getContent() == null ? "" : doc.getContent();
            double score = score(q, doc.getTitle() + " " + doc.getDisease() + " " + content);
            if (score > 0) {
                hits.add(new KnowledgeHitVO(doc.getDocNo(), doc.getTitle(), excerpt(content, 180),
                        score, false, content, pick(doc.getKeyThreshold(), "")));
            }
        }
        hits.sort((a, b) -> Double.compare(b.score(), a.score()));
        if (hits.size() > topK) {
            hits = new ArrayList<>(hits.subList(0, topK));
        }
        log.info("关键词兜底检索完成：queryLength={}, crop={}, hits={}", q.length(), crop, hits.size());
        return new SearchResponse(hits, false, null);
    }

    private double score(String query, String text) {
        if (query.isBlank()) {
            return 0;
        }
        double score = 0;
        String lower = text.toLowerCase();
        for (String token : query.split("[\\s,，。；;、]+")) {
            if (token.length() >= 2 && lower.contains(token.toLowerCase())) {
                score += 1;
            }
        }
        return score;
    }

    private List<KnowledgeHitVO> toVO(List<VectorHit> hits) {
        List<KnowledgeHitVO> result = new ArrayList<>();
        for (VectorHit hit : hits) {
            result.add(new KnowledgeHitVO(
                    String.valueOf(hit.metadata().getOrDefault("docNo", "资料")),
                    String.valueOf(hit.metadata().getOrDefault("title", "未知资料")),
                    excerpt(hit.text(), 180),
                    hit.score(),
                    false,
                    hit.text(),
                    String.valueOf(hit.metadata().getOrDefault("keyThreshold", ""))
            ));
        }
        return result;
    }

    private String docKeyThreshold(Long documentId) {
        return keyThresholds.getOrDefault(documentId, "");
    }

    private static String pick(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private String excerpt(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "…";
    }

    private List<String> split(String text, int size) {
        List<String> parts = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return parts;
        }
        for (int i = 0; i < text.length(); i += size) {
            parts.add(text.substring(i, Math.min(text.length(), i + size)));
        }
        return parts;
    }
}
