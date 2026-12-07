package com.example.agri.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("kb_document")
public class KbDocument {
    private Long id;
    private String title;
    private String crop;
    private String disease;
    private String sourceName;
    private String sourceUrl;
    private String content;
    private Integer status;
    private String docNo;
    private String sourceLevel;
    private String keyThreshold;
}
