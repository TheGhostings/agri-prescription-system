package com.example.agri.service;

import com.example.agri.dto.response.KnowledgeHitVO;
import com.example.agri.entity.PestRule;
import com.example.agri.store.DataStore;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class RuleEngineService {
    public record Decision(String action, PestRule rule, String reason) {
    }

    private final DataStore dataStore;
    private final DocumentRuleService documentRuleService;

    public RuleEngineService(DataStore dataStore, DocumentRuleService documentRuleService) {
        this.dataStore = dataStore;
        this.documentRuleService = documentRuleService;
    }

    public Decision evaluate(String crop, String disease, BigDecimal leafRate, BigDecimal diseaseIndex) {
        return evaluate(crop, disease, leafRate, diseaseIndex, List.of(), "");
    }

    public Decision evaluate(String crop, String disease, BigDecimal leafRate, BigDecimal diseaseIndex,
                             List<KnowledgeHitVO> hits, String symptomText) {
        PestRule rule = dataStore.findRule(crop, disease);
        if (rule == null) {
            PestRule documentRule = documentRuleService.build(crop, disease, hits, symptomText);
            if (documentRule != null) {
                return new Decision("PRESCRIBE", documentRule, null);
            }
            if (hits != null && !hits.isEmpty()) {
                return new Decision("BLOCKED", null,
                        "资料已命中，但未找到该作物的具体防治方法。请在病害猜测里填写明确病害，例如“高粱丝黑穗病”“高粱蚜”。");
            }
            return new Decision("BLOCKED", null, "未找到对应作物/病害的防治启动规则，不能生成用药处方");
        }

        if (rule.getMinLeafRate() == null && rule.getMinDiseaseIndex() == null) {
            return new Decision("PRESCRIBE", rule, null);
        }
        if (leafRate == null && diseaseIndex == null) {
            return new Decision("BLOCKED", rule, "还缺少病害程度信息，请选择病斑多少或病情轻重，或在描述里写明");
        }

        boolean leafOk = leafRate != null && rule.getMinLeafRate() != null
                && leafRate.compareTo(rule.getMinLeafRate()) >= 0;
        boolean indexOk = diseaseIndex != null && rule.getMinDiseaseIndex() != null
                && diseaseIndex.compareTo(rule.getMinDiseaseIndex()) >= 0;
        if (!leafOk && !indexOk) {
            return new Decision("BLOCKED", rule,
                    "病叶率或病情指数未达到防治启动指标，不生成用药处方");
        }
        return new Decision("PRESCRIBE", rule, null);
    }
}
