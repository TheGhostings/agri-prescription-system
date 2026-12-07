package com.example.agri.vector;

import java.util.List;
import java.util.Map;

public interface VectorStorePort {
    void upsert(String id, String text, Map<String, Object> metadata);

    List<VectorHit> search(String query, String crop, int topK);
}
