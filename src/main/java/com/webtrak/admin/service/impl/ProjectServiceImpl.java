package com.webtrak.admin.service.impl;

import com.webtrak.admin.client.AuthServiceClient;
import com.webtrak.admin.client.dto.AuthUserSummaryDto;
import com.webtrak.admin.dto.ProjectDto;
import com.webtrak.admin.entity.Allocation;
import com.webtrak.admin.entity.Project;
import com.webtrak.admin.exception.BusinessException;
import com.webtrak.admin.exception.ResourceNotFoundException;
import com.webtrak.admin.repository.AllocationRepository;
import com.webtrak.admin.repository.ProjectRepository;
import com.webtrak.admin.service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final AllocationRepository allocationRepository;
    private final AuthServiceClient authServiceClient;

    @Override
    @Transactional
    public ProjectDto create(ProjectDto dto, String bearerToken) {
        if (dto.getName() == null || dto.getName().isBlank()) {
            throw new BusinessException("Project name is required and cannot be blank.");
        }
        String name = dto.getName().trim();
        if (projectRepository.findByNameIgnoreCase(name).isPresent()) {
            throw new BusinessException("Project with name already exists: \"" + name + "\". Use a different name.");
        }
        // Never set managerUserId to a user that does not exist or is an INTERN.
        if (dto.getManagerUserId() != null) {
            if (!authServiceClient.userExists(dto.getManagerUserId())) {
                throw new BusinessException("Manager user not found with id: " + dto.getManagerUserId() + ". Create the user first via POST /auth/users (ADMIN only), or assign manager via allocation (HR only).");
            }
            ensureUserCanBeManager(dto.getManagerUserId(), bearerToken);
            // One manager can manage only one project at a time.
            if (!projectRepository.findByManagerUserId(dto.getManagerUserId()).isEmpty()) {
                throw new BusinessException("User " + dto.getManagerUserId() + " is already manager of another project. One manager can manage only one project at a time.");
            }
        }
        Project entity = Project.builder()
                .name(name)
                .managerUserId(dto.getManagerUserId())
                .build();
        entity = projectRepository.save(entity);
        return toDto(entity);
    }

    @Override
    public ProjectDto getById(Long id) {
        Project entity = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
        return toDto(entity);
    }

    @Override
    public List<ProjectDto> getAll() {
        return projectRepository.findAll().stream().map(ProjectServiceImpl::toDto).collect(Collectors.toList());
    }

    @Override
    public List<ProjectDto> getManagedByManager(Long managerUserId) {
        return projectRepository.findByManagerUserId(managerUserId).stream()
                .map(ProjectServiceImpl::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<ProjectDto> getProjectsForUser(Long userId) {
        return allocationRepository.findByUserId(userId).stream()
                .map(Allocation::getProject)
                .distinct()
                .map(ProjectServiceImpl::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ProjectDto update(Long id, ProjectDto dto, String bearerToken) {
        if (dto.getName() != null && dto.getName().isBlank()) {
            throw new BusinessException("Project name cannot be blank.");
        }
        if (dto.getName() != null) {
            String name = dto.getName().trim();
            projectRepository.findByNameIgnoreCase(name).ifPresent(existing -> {
                if (!existing.getId().equals(id)) {
                    throw new BusinessException("Project with name already exists: \"" + name + "\". Use a different name.");
                }
            });
        }
        // Never set managerUserId to a user that does not exist or is an INTERN.
        if (dto.getManagerUserId() != null) {
            if (!authServiceClient.userExists(dto.getManagerUserId())) {
                throw new BusinessException("Manager user not found with id: " + dto.getManagerUserId() + ". Create the user first via POST /auth/users (ADMIN only), or assign manager via allocation (HR only).");
            }
            ensureUserCanBeManager(dto.getManagerUserId(), bearerToken);
            // One manager can manage only one project at a time (no other project may have this manager).
            List<Project> otherProjectsWithThisManager = projectRepository.findByManagerUserId(dto.getManagerUserId()).stream()
                    .filter(p -> !p.getId().equals(id))
                    .toList();
            if (!otherProjectsWithThisManager.isEmpty()) {
                throw new BusinessException("User " + dto.getManagerUserId() + " is already manager of another project. One manager can manage only one project at a time.");
            }
        }
        Project entity = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
        if (dto.getName() != null) entity.setName(dto.getName().trim());
        entity.setManagerUserId(dto.getManagerUserId());
        entity = projectRepository.save(entity);
        return toDto(entity);
    }

    /** Only an EMPLOYEE (userType) without ADMIN/HR role can be a project manager. INTERN, HR, ADMIN cannot. */
    private void ensureUserCanBeManager(Long userId, String bearerToken) {
        if (userId == null || bearerToken == null || bearerToken.isBlank()) return;
        AuthUserSummaryDto user = authServiceClient.getUserById(userId, bearerToken);
        if (user == null) return;
        if ("INTERN".equalsIgnoreCase(user.getUserType())) {
            throw new BusinessException("Only an employee can be a manager of a project. User " + userId + " is an INTERN.");
        }
        java.util.List<String> roles = user.getRoles() != null ? user.getRoles() : java.util.Collections.emptyList();
        if (roles.stream().anyMatch(r -> "ADMIN".equalsIgnoreCase(r != null ? r.trim() : ""))) {
            throw new BusinessException("Only an employee can be a manager of a project. User " + userId + " has ADMIN role.");
        }
        if (roles.stream().anyMatch(r -> "HR".equalsIgnoreCase(r != null ? r.trim() : ""))) {
            throw new BusinessException("Only an employee can be a manager of a project. User " + userId + " has HR role.");
        }
    }

    private static ProjectDto toDto(Project e) {
        return ProjectDto.builder()
                .id(e.getId())
                .name(e.getName())
                .managerUserId(e.getManagerUserId())
                .build();
    }
}
