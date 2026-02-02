package com.webtrak.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One manager per project; manager auto-assigned via allocation.
 * id is set by server on create; do not send id in POST body.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Project. id is set by server; omit for POST.")
public class ProjectDto {

    @Schema(description = "Project ID (set by server)", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;
    private String name;
    private Long managerUserId;
}
