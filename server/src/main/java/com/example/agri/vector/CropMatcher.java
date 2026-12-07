package com.example.agri.vector;

import java.util.Set;

public final class CropMatcher {
    private static final Set<String> HORTICULTURE = Set.of(
            "豇豆", "韭菜", "芹菜", "葱", "番茄", "黄瓜", "苹果", "柑橘", "茶树",
            "蔬菜", "果树", "园艺", "设施蔬菜", "设施番茄", "设施黄瓜"
    );

    private static final Set<String> SUPPORTED = Set.of(
            "综合", "园艺", "粮食作物", "杂粮", "蔬菜", "果树",
            "小麦", "玉米", "马铃薯", "谷子", "高粱", "大豆",
            "油菜", "向日葵", "花生", "豇豆", "韭菜", "芹菜", "葱",
            "番茄", "黄瓜", "苹果", "柑橘", "茶树",
            "设施蔬菜", "设施番茄", "设施黄瓜"
    );

    private CropMatcher() {
    }

    public static boolean matches(String requestedCrop, String metadataCrop) {
        if (requestedCrop == null || requestedCrop.isBlank()) {
            return true;
        }
        if (metadataCrop == null || metadataCrop.isBlank()) {
            return true;
        }
        if (requestedCrop.equals(metadataCrop)) {
            return true;
        }
        if ("综合".equals(metadataCrop) || "综合".equals(requestedCrop)) {
            return true;
        }
        return "园艺".equals(metadataCrop) && HORTICULTURE.contains(requestedCrop);
    }

    public static boolean supported(String crop) {
        return crop != null && SUPPORTED.contains(crop.trim());
    }
}
