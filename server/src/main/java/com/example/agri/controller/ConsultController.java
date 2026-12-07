package com.example.agri.controller;

import com.example.agri.common.Result;
import com.example.agri.dto.request.ConsultRequest;
import com.example.agri.dto.response.ConsultResponse;
import com.example.agri.service.PrescriptionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/consult")
public class ConsultController {
    private final PrescriptionService prescriptionService;

    public ConsultController(PrescriptionService prescriptionService) {
        this.prescriptionService = prescriptionService;
    }

    @PostMapping
    public Result<ConsultResponse> consult(@Valid @RequestBody ConsultRequest request) {
        return Result.ok(prescriptionService.consult(request));
    }
}
