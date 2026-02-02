package com.webtrak.admin.service;

import com.webtrak.admin.dto.ProjectDto;

import java.util.List;

/**
 * Project management. One manager per project; manager auto-assigned via allocation.
 */
public interface ProjectService {

    ProjectDto create(ProjectDto dto, String bearerToken);

    ProjectDto getById(Long id);

    List<ProjectDto> getAll();

    /** Projects managed by the given manager userId (for MANAGER role). */
    List<ProjectDto> getManagedByManager(Long managerUserId);

    /** Projects the user is allocated to (for EMPLOYEE role). */
    List<ProjectDto> getProjectsForUser(Long userId);

    ProjectDto update(Long id, ProjectDto dto, String bearerToken);
}
