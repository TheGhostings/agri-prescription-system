package com.example.agri.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("audit_log")
public class AuditLog {
    private Long id;
    private String traceId;
    private Long operatorId;
    private String operation;
    private String detail;
    private String createTime;
}
