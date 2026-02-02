package com.webtrak.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Allocation. id is set by server; omit for POST.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Allocation. id is set by server; omit for POST.")
public class AllocationDto {

    @Schema(description = "Allocation ID (set by server)", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;
    private Long projectId;
    private Long userId;
    private String role;
    private LocalDate startDate;
    private LocalDate endDate;
}
