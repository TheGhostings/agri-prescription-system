package com.example.agri.controller;

import com.example.agri.common.Result;
import com.example.agri.service.AiClientService;
import com.example.agri.service.CalendarService;
import com.example.agri.store.DataStore;
import com.example.agri.vector.VectorStorePort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class HealthController {
    private final DataStore dataStore;
    private final VectorStorePort vectorStore;
    private final AiClientService aiClient;
    private final CalendarService calendarService;

    public HealthController(DataStore dataStore, VectorStorePort vectorStore,
                            AiClientService aiClient, CalendarService calendarService) {
        this.dataStore = dataStore;
        this.vectorStore = vectorStore;
        this.aiClient = aiClient;
        this.calendarService = calendarService;
    }

    @GetMapping("/api/v1/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> components = new LinkedHashMap<>();
        boolean dbUp = check("database", components, () -> dataStore.countTraces() >= 0);
        boolean vectorUp = check("vector", components,
                () -> !vectorStore.search("health", null, 1).isEmpty() || true);
        check("model", components, aiClient::enabled);
        check("calendar", components, calendarService::configured);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", dbUp && vectorUp ? "UP" : "DEGRADED");
        body.put("service", "agri-prescription");
        body.put("time", System.currentTimeMillis());
        body.put("components", components);
        return Result.ok(body);
    }

    private boolean check(String name, Map<String, Object> components, Check check) {
        try {
            boolean ok = check.run();
            components.put(name, ok ? "UP" : "DEGRADED");
            return ok;
        } catch (Exception e) {
            components.put(name, "DOWN: " + e.getClass().getSimpleName());
            return false;
        }
    }

    @FunctionalInterface
    private interface Check {
        boolean run();
    }
}
