package com.webtrak.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Bench allocation is system-managed only.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BenchEntryDto {

    private Long id;
    private Long userId;
    private LocalDate startDate;
    private LocalDate endDate;
}
