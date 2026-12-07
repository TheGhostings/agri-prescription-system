package com.example.agri.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("pest_rule")
public class PestRule {
    private Long id;
    private String crop;
    private String disease;
    private BigDecimal minLeafRate;
    private BigDecimal minDiseaseIndex;
    private String riskLevel;
    private String action;
    private String startCondition;
    private String agentName;
    private String formulation;
    private String concentration;
    private String dosagePerMu;
    private String applicationWindow;
    private String precautions;
    private Long documentId;
}
