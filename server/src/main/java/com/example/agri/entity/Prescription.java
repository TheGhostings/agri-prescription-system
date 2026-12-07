package com.example.agri.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("prescription")
public class Prescription {
    private Long id;
    private Long sessionId;
    private Long userId;
    private String diseaseName;
    private String startCondition;
    private String agentName;
    private String formulation;
    private String concentration;
    private String dosagePerMu;
    private String applicationWindow;
    private String precautions;
    private String ragRefs;
    private String ruleHit;
    private String status;
    private Long reviewerId;
    private String reviewerNote;
    private String createTime;
}
