package com.example.agri.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("consultation_trace")
public class ConsultationTrace {
    private Long id;
    private String traceId;
    private Long userId;
    private Long sessionId;
    private String requestPayload;
    private String responsePayload;
    private String ruleHit;
    private String resultStatus;
    private Integer degraded;
    private String degradeReason;
    private String createTime;
}
