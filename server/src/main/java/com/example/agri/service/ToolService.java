package com.example.agri.service;

import com.example.agri.dto.request.AppointmentRequest;
import com.example.agri.dto.response.AppointmentVO;
import com.example.agri.dto.response.WeatherVO;
import com.example.agri.entity.ExpertAppointment;
import com.example.agri.security.UserContext;
import com.example.agri.store.DataStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ToolService {
    private final DataStore dataStore;
    private final CalendarService calendarService;
    private final String weatherKey;

    public ToolService(DataStore dataStore, CalendarService calendarService,
                       @Value("${WEATHER_API_KEY:}") String weatherKey) {
        this.dataStore = dataStore;
        this.calendarService = calendarService;
        this.weatherKey = weatherKey;
    }

    public WeatherVO weather(String crop, String disease) {
        boolean degraded = weatherKey == null || weatherKey.isBlank();
        return new WeatherVO(
                crop == null ? "通用" : crop,
                disease == null ? "通用" : disease,
                "未来24小时晴暖、无降水时段",
                "建议选择上午9时至11时或下午15时后施药，避开高温与降雨。",
                degraded,
                degraded ? "未配置天气服务，使用演示天气窗口" : null
        );
    }

    public AppointmentVO create(AppointmentRequest request) {
        CalendarService.CalendarResult calendar =
                calendarService.create(request, UserContext.userId());
        ExpertAppointment a = new ExpertAppointment();
        a.setUserId(UserContext.userId());
        a.setExpertName(request.expertName());
        a.setAppointmentTime(request.appointmentTime());
        a.setTopic(request.topic());
        a.setCalendarTrace(calendar.traceId());
        Long id = dataStore.saveAppointment(a);
        ExpertAppointment saved = dataStore.listAppointmentsByUser(UserContext.userId()).stream()
                .filter(x -> x.getId().equals(id))
                .findFirst()
                .orElse(a);
        return new AppointmentVO(saved.getId(), saved.getExpertName(), saved.getAppointmentTime(),
                saved.getTopic(), saved.getCalendarTrace(), saved.getStatus(),
                calendar.degraded(), calendar.degradeReason());
    }

    public List<AppointmentVO> mine() {
        return dataStore.listAppointmentsByUser(UserContext.userId()).stream()
                .map(a -> new AppointmentVO(a.getId(), a.getExpertName(), a.getAppointmentTime(),
                        a.getTopic(), a.getCalendarTrace(), a.getStatus(), false, null))
                .toList();
    }
}
