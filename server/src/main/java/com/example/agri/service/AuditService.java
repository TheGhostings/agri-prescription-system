package com.example.agri.service;

import com.example.agri.common.TraceContext;
import com.example.agri.entity.AuditLog;
import com.example.agri.security.UserContext;
import com.example.agri.store.DataStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class AuditService {
    private final DataStore dataStore;
    private final ObjectMapper objectMapper;

    public AuditService(DataStore dataStore, ObjectMapper objectMapper) {
        this.dataStore = dataStore;
        this.objectMapper = objectMapper;
    }

    public void record(String operation, Object detail) {
        AuditLog log = new AuditLog();
        log.setTraceId(TraceContext.get());
        log.setOperatorId(UserContext.userId());
        log.setOperation(operation);
        log.setDetail(toJson(detail));
        log.setCreateTime(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        dataStore.saveAuditLog(log);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return String.valueOf(value);
        }
    }
}
