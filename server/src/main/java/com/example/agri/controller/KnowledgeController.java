package com.example.agri.controller;

import com.example.agri.common.Result;
import com.example.agri.dto.response.SearchResponse;
import com.example.agri.service.KnowledgeService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/knowledge")
public class KnowledgeController {
    private final KnowledgeService knowledgeService;

    public KnowledgeController(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    @GetMapping("/search")
    public Result<SearchResponse> search(@RequestParam String q,
                                         @RequestParam(required = false) String crop) {
        return Result.ok(knowledgeService.search(q, crop));
    }
}
