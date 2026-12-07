package com.example.agri.controller;

import com.example.agri.common.Result;
import com.example.agri.dto.request.AppointmentRequest;
import com.example.agri.dto.response.AppointmentVO;
import com.example.agri.dto.response.ImageUploadVO;
import com.example.agri.dto.response.WeatherVO;
import com.example.agri.service.FileStorageService;
import com.example.agri.service.ToolService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tools")
public class ToolController {
    private final ToolService toolService;
    private final FileStorageService fileStorageService;

    public ToolController(ToolService toolService, FileStorageService fileStorageService) {
        this.toolService = toolService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/weather")
    public Result<WeatherVO> weather(@RequestParam(required = false) String crop,
                                     @RequestParam(required = false) String disease) {
        return Result.ok(toolService.weather(crop, disease));
    }

    @PostMapping("/appointments")
    public Result<AppointmentVO> createAppointment(@Valid @RequestBody AppointmentRequest request) {
        return Result.ok(toolService.create(request));
    }

    @GetMapping("/appointments")
    public Result<List<AppointmentVO>> myAppointments() {
        return Result.ok(toolService.mine());
    }

    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<ImageUploadVO> uploadImage(@RequestParam("file") MultipartFile file) {
        return Result.ok(fileStorageService.store(file));
    }
}
