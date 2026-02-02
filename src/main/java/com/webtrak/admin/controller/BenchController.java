package com.webtrak.admin.controller;

import com.webtrak.admin.dto.BenchEntryDto;
import com.webtrak.admin.service.BenchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Bench: system-managed only (read-only API or internal).
 */
@RestController
@RequestMapping("/api/bench")
@RequiredArgsConstructor
public class BenchController {

    private final BenchService benchService;

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<BenchEntryDto>> getByUser(@PathVariable Long userId) {
        List<BenchEntryDto> list = benchService.getByUser(userId);
        return ResponseEntity.ok(list);
    }

    @GetMapping
    public ResponseEntity<List<BenchEntryDto>> getAll() {
        List<BenchEntryDto> list = benchService.getAll();
        return ResponseEntity.ok(list);
    }
}
