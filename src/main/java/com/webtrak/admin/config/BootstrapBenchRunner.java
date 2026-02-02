package com.webtrak.admin.config;

import com.webtrak.admin.entity.Allocation;
import com.webtrak.admin.entity.BenchEntry;
import com.webtrak.admin.repository.AllocationRepository;
import com.webtrak.admin.repository.BenchEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * On startup, backfill bench entries for users who have ended allocations but no open bench entry.
 * This ensures GET /api/bench returns data for users who came off projects before this logic existed.
 */
@Component
@RequiredArgsConstructor
public class BootstrapBenchRunner implements ApplicationRunner {

    private final AllocationRepository allocationRepository;
    private final BenchEntryRepository benchEntryRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<Allocation> ended = allocationRepository.findByEndDateIsNotNull();
        if (ended.isEmpty()) return;

        // Per user: latest allocation end date
        Map<Long, java.time.LocalDate> userIdToLatestEndDate = ended.stream()
                .collect(Collectors.toMap(Allocation::getUserId, Allocation::getEndDate, (a, b) -> a.isAfter(b) ? a : b));

        for (Map.Entry<Long, java.time.LocalDate> e : userIdToLatestEndDate.entrySet()) {
            Long userId = e.getKey();
            java.time.LocalDate startDate = e.getValue();
            if (benchEntryRepository.findFirstByUserIdAndEndDateIsNull(userId).isEmpty()) {
                BenchEntry bench = BenchEntry.builder()
                        .userId(userId)
                        .startDate(startDate)
                        .endDate(null)
                        .build();
                benchEntryRepository.save(bench);
            }
        }
    }
}
