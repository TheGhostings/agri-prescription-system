package com.example.agri.dto.response;

import java.util.List;

public record HandoffDetailVO(
        HandoffTicketVO ticket,
        List<HandoffMessageVO> messages
) {
}
