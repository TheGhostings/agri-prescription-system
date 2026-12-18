package com.example.agri.service;

import com.example.agri.common.BusinessException;
import com.example.agri.dto.request.AppointmentRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalendarServiceTest {

    @Test
    void missingEndpointUsesLocalTrace() {
        CalendarService service = new CalendarService(new ObjectMapper(), "");

        CalendarService.CalendarResult result = service.create(request(), 1L);

        assertTrue(result.degraded());
        assertTrue(result.traceId().startsWith("LOCAL-CAL-"));
    }

    @Test
    void conflictResponseBecomesBusinessException() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/events", exchange -> {
            exchange.sendResponseHeaders(409, -1);
            exchange.close();
        });
        server.start();
        try {
            String endpoint = "http://127.0.0.1:" + server.getAddress().getPort() + "/events";
            CalendarService service = new CalendarService(new ObjectMapper(), endpoint);

            BusinessException exception = assertThrows(BusinessException.class,
                    () -> service.create(request(), 1L));

            assertEquals(409, exception.code());
            assertTrue(exception.getMessage().contains("已有预约"));
        } finally {
            server.stop(0);
        }
    }

    private AppointmentRequest request() {
        return new AppointmentRequest("王农技", "2026-12-12 09:00", "人工工单复核");
    }
}
