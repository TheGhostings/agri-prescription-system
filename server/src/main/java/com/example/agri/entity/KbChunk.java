package com.example.agri.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("kb_chunk")
public class KbChunk {
    private Long id;
    private Long documentId;
    private Integer chunkNo;
    private String content;
    private String embeddingId;
    private String sourceLabel;
    private String documentTitle;
    private String crop;
    private String disease;
}
