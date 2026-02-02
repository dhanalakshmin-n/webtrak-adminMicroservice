package com.webtrak.admin.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    @GetMapping("/")
    public ResponseEntity<Map<String, String>> root() {
        return ResponseEntity.ok(Map.of(
                "service", "admin-service",
                "status", "running",
                "projects", "GET/POST/PUT /api/projects",
                "allocations", "GET/POST/PUT /api/allocations",
                "bench", "GET /api/bench"
        ));
    }
}
