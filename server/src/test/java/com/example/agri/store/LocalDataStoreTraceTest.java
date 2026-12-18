package com.example.agri.store;

import com.example.agri.entity.ConsultationTrace;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class LocalDataStoreTraceTest {

    @Test
    void saveTraceKeepsAuditRecord(@TempDir Path tempDir) {
        LocalDataStore store = new LocalDataStore(new ObjectMapper(), tempDir.resolve("local-store.json"));
        ConsultationTrace trace = new ConsultationTrace();
        trace.setTraceId("T-TEST-001");
        trace.setUserId(1L);

        assertNull(trace.getId());
        assertEquals(0, store.countTraces());

        store.saveTrace(trace);

        assertNotNull(trace.getId());
        assertNotNull(trace.getCreateTime());
        assertEquals(1, store.countTraces());
    }
}
