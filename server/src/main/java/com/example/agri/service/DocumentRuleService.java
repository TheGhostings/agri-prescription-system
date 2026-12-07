package com.example.agri.service;

import com.example.agri.dto.response.KnowledgeHitVO;
import com.example.agri.entity.PestRule;
import com.example.agri.vector.CropMatcher;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DocumentRuleService {
    private static final List<String> AGENTS = List.of(
            "氟唑菌酰羟胺", "吡唑醚菌酯", "苯醚甲环唑", "丙环唑", "戊唑醇", "咪鲜胺",
            "代森锰锌", "甲基硫菌灵", "咯菌腈", "噻虫嗪", "噻虫胺", "吡虫啉",
            "高效氯氟氰菊酯", "溴氰虫酰胺", "氯虫苯甲酰胺", "甲氨基阿维菌素苯甲酸盐",
            "阿维菌素", "多杀霉素", "苦参碱", "苏云金杆菌", "金龟子绿僵菌",
            "球孢白僵菌", "烯酰吗啉", "啶酰菌胺", "腐霉利", "氟啶胺", "稻瘟灵",
            "噻呋酰胺", "春雷霉素", "中生菌素", "井冈霉素"
    );

    private static final List<String> FORMULATIONS = List.of(
            "水分散粒剂", "悬浮剂", "可湿性粉剂", "乳油", "颗粒剂", "水剂", "微乳剂"
    );

    private static final List<String> WINDOWS = List.of(
            "发病初期", "发生初期", "播前", "播种期", "苗期", "抽穗扬花期",
            "喇叭口期", "现蕾期", "花期", "开花期", "幼果期", "果实膨大期",
            "成熟期", "采收期", "收获期"
    );

    private static final List<String> GENERIC_CROPS = List.of(
            "综合", "园艺", "粮食作物", "杂粮", "蔬菜", "果树", "设施蔬菜", "通用"
    );

    private final AiClientService aiClient;

    public DocumentRuleService(AiClientService aiClient) {
        this.aiClient = aiClient;
    }

    public PestRule build(String crop, String disease, List<KnowledgeHitVO> hits, String symptomText) {
        if (hits == null || hits.isEmpty() || !CropMatcher.supported(crop)) {
            return null;
        }
        KnowledgeHitVO best = null;
        String reference = "";
        for (KnowledgeHitVO hit : hits) {
            String candidate = pick(hit.sourceText(), hit.quote());
            String haystack = candidate + " " + hit.title() + " " + pick(hit.keyThreshold(), "");
            if (GENERIC_CROPS.contains(crop) || haystack.contains(crop)) {
                best = hit;
                reference = candidate;
                break;
            }
        }
        if (best == null) {
            return null;
        }
        String docNo = pick(best.docNo(), "资料");

        AiClientService.PrescriptionDraft draft =
                aiClient.extractPrescription(crop, disease, reference);
        String aiAgent = draft == null ? "" : pick(draft.agentName(), "");
        if (!aiAgent.isBlank() && !reference.contains(aiAgent)) {
            aiAgent = "";
        }

        PestRule rule = new PestRule();
        rule.setId(-1L);
        rule.setCrop(crop);
        rule.setDisease(disease == null || disease.isBlank() ? "未明确病害" : disease);
        rule.setMinLeafRate(null);
        rule.setMinDiseaseIndex(null);
        rule.setRiskLevel("MEDIUM");
        rule.setAction("PRESCRIBE");
        rule.setStartCondition(startCondition(best.keyThreshold(), reference, symptomText));
        rule.setAgentName(pick(aiAgent,
                pick(firstContaining(reference, AGENTS), "按资料登记药剂选用（详见【" + docNo + "】）")));
        rule.setFormulation(pick(draft == null ? "" : draft.formulation(),
                pick(firstContaining(reference, FORMULATIONS), "按资料登记剂型")));
        rule.setConcentration(pick(draft == null ? "" : draft.concentration(), "按资料标签推荐浓度"));
        rule.setDosagePerMu(pick(draft == null ? "" : draft.dosagePerMu(), "按资料标签推荐亩用量"));
        rule.setApplicationWindow(pick(draft == null ? "" : draft.applicationWindow(),
                pick(firstContaining(reference, WINDOWS), "按资料标注的防治适期")));
        String basePrecaution = pick(draft == null ? "" : draft.precautions(),
                "严格按农药标签用药，遵守安全间隔期");
        rule.setPrecautions("【毕业演示规则】" + basePrecaution
                + "；依据资料【" + docNo + "】整理，非田间实测阈值。");
        return rule;
    }

    private String startCondition(String keyThreshold, String reference, String symptomText) {
        StringBuilder sb = new StringBuilder("资料命中且属于资料防治范围");
        String key = pick(keyThreshold, "");
        if (!key.isBlank()) {
            sb.append("；资料要点：").append(key);
        } else if (symptomText != null && !symptomText.isBlank()) {
            sb.append("；症状依据：").append(excerpt(symptomText, 120));
        } else {
            sb.append("；资料依据：").append(excerpt(reference, 120));
        }
        return sb.toString();
    }

    private static String firstContaining(String text, List<String> candidates) {
        if (text == null) {
            return "";
        }
        for (String candidate : candidates) {
            if (text.contains(candidate)) {
                return candidate;
            }
        }
        return "";
    }

    private static String pick(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static String excerpt(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "…";
    }
}
