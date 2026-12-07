package com.example.agri.controller;

import com.example.agri.common.Result;
import com.example.agri.dto.request.ReviewRequest;
import com.example.agri.dto.response.PrescriptionVO;
import com.example.agri.service.PrescriptionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/prescriptions")
public class PrescriptionController {
    private final PrescriptionService prescriptionService;

    public PrescriptionController(PrescriptionService prescriptionService) {
        this.prescriptionService = prescriptionService;
    }

    @GetMapping("/mine")
    public Result<List<PrescriptionVO>> mine() {
        return Result.ok(prescriptionService.mine());
    }

    @GetMapping("/{id}")
    public Result<PrescriptionVO> detail(@PathVariable Long id) {
        return Result.ok(prescriptionService.detail(id));
    }

    @PostMapping("/{id}/review")
    public Result<PrescriptionVO> review(@PathVariable Long id,
                                         @Valid @RequestBody ReviewRequest request) {
        return Result.ok(prescriptionService.review(id, request));
    }
}
