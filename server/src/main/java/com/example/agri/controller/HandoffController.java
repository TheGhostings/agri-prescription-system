package com.example.agri.controller;

import com.example.agri.common.Result;
import com.example.agri.dto.request.HandoffPrescriptionRequest;
import com.example.agri.dto.request.HandoffReplyRequest;
import com.example.agri.dto.response.HandoffDetailVO;
import com.example.agri.dto.response.HandoffMessageVO;
import com.example.agri.dto.response.HandoffTicketVO;
import com.example.agri.dto.response.PrescriptionVO;
import com.example.agri.service.HandoffService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/handoffs")
public class HandoffController {
    private final HandoffService handoffService;

    public HandoffController(HandoffService handoffService) {
        this.handoffService = handoffService;
    }

    @GetMapping
    public Result<List<HandoffTicketVO>> list() {
        return Result.ok(handoffService.list());
    }

    @GetMapping("/mine")
    public Result<List<HandoffTicketVO>> mine() {
        return Result.ok(handoffService.list());
    }

    @GetMapping("/{id}")
    public Result<HandoffDetailVO> detail(@PathVariable Long id) {
        return Result.ok(handoffService.detail(id));
    }

    @PostMapping("/{id}/reply")
    public Result<HandoffMessageVO> reply(@PathVariable Long id,
                                          @Valid @RequestBody HandoffReplyRequest request) {
        return Result.ok(handoffService.reply(id, request));
    }

    @PostMapping("/{id}/prescription")
    public Result<PrescriptionVO> createPrescription(@PathVariable Long id,
                                                     @Valid @RequestBody HandoffPrescriptionRequest request) {
        return Result.ok(handoffService.createPrescription(id, request));
    }
}
