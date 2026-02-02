package com.webtrak.admin.service.impl;

import com.webtrak.admin.dto.BenchEntryDto;
import com.webtrak.admin.entity.BenchEntry;
import com.webtrak.admin.repository.BenchEntryRepository;
import com.webtrak.admin.service.BenchService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Bench: system-managed only. Read-only API returns entries from DB.
 */
@Service
@RequiredArgsConstructor
public class BenchServiceImpl implements BenchService {

    private final BenchEntryRepository benchEntryRepository;

    @Override
    public List<BenchEntryDto> getByUser(Long userId) {
        return benchEntryRepository.findByUserId(userId).stream().map(BenchServiceImpl::toDto).collect(Collectors.toList());
    }

    @Override
    public List<BenchEntryDto> getAll() {
        return benchEntryRepository.findAll().stream().map(BenchServiceImpl::toDto).collect(Collectors.toList());
    }

    private static BenchEntryDto toDto(BenchEntry e) {
        return BenchEntryDto.builder()
                .id(e.getId())
                .userId(e.getUserId())
                .startDate(e.getStartDate())
                .endDate(e.getEndDate())
                .build();
    }
}
