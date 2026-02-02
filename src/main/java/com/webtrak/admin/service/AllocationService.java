package com.webtrak.admin.service;

import com.webtrak.admin.dto.AllocationDto;

import java.util.List;

/**
 * Allocation management. Updates must preserve history. Manager auto-assigned via allocation.
 */
public interface AllocationService {

    AllocationDto create(AllocationDto dto, String bearerToken);

    AllocationDto getById(Long id);

    List<AllocationDto> getByProject(Long projectId);

    List<AllocationDto> getByUser(Long userId);

    List<AllocationDto> getAll();

    AllocationDto update(Long id, AllocationDto dto, String bearerToken);
}
