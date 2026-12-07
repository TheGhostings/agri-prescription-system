package com.example.agri.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("expert_appointment")
public class ExpertAppointment {
    private Long id;
    private Long userId;
    private String expertName;
    private String appointmentTime;
    private String topic;
    private String calendarTrace;
    private String status;
    private String createTime;
}
