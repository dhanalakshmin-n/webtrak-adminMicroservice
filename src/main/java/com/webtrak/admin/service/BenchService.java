package com.webtrak.admin.service;

import com.webtrak.admin.dto.BenchEntryDto;

import java.util.List;

/**
 * Bench management. System-managed only (no manual create/update from API if required).
 */
public interface BenchService {

    List<BenchEntryDto> getByUser(Long userId);

    List<BenchEntryDto> getAll();
}
