package com.example.agri.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("symptom_session")
public class SymptomSession {
    private Long id;
    private Long userId;
    private String crop;
    private String diseaseGuess;
    private String symptomText;
    private String imageUrls;
    private BigDecimal leafRate;
    private BigDecimal diseaseIndex;
    private String inputType;
    private String createTime;
}
