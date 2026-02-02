package com.webtrak.admin.service.impl;

import com.webtrak.admin.client.AuthServiceClient;
import com.webtrak.admin.client.dto.AuthUserSummaryDto;
import com.webtrak.admin.dto.AllocationDto;
import com.webtrak.admin.entity.Allocation;
import com.webtrak.admin.entity.BenchEntry;
import com.webtrak.admin.entity.Project;
import com.webtrak.admin.exception.BusinessException;
import com.webtrak.admin.exception.ResourceNotFoundException;
import com.webtrak.admin.repository.AllocationRepository;
import com.webtrak.admin.repository.BenchEntryRepository;
import com.webtrak.admin.repository.ProjectRepository;
import com.webtrak.admin.service.AllocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import static java.util.Collections.emptyList;

@Service
@RequiredArgsConstructor
public class AllocationServiceImpl implements AllocationService {

    private static final String ROLE_MANAGER = "MANAGER";
    private static final String ROLE_EMPLOYEE = "EMPLOYEE";

    private final AllocationRepository allocationRepository;
    private final ProjectRepository projectRepository;
    private final BenchEntryRepository benchEntryRepository;
    private final AuthServiceClient authServiceClient;

    @Override
    @Transactional
    public AllocationDto create(AllocationDto dto, String bearerToken) {
        if (!authServiceClient.userExists(dto.getUserId())) {
            throw new BusinessException("User not found with id: " + dto.getUserId() + ". Create the user first via POST /auth/users (ADMIN only).");
        }
        Project project = projectRepository.findById(dto.getProjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + dto.getProjectId()));

        ensureNoOverlappingAllocationOnSameProject(dto.getUserId(), dto.getProjectId(), dto.getStartDate(), dto.getEndDate(), null);

        if (ROLE_MANAGER.equalsIgnoreCase(dto.getRole())) {
            ensureUserCanBeManager(dto.getUserId(), bearerToken);
            ensureOneManagerPerProject(project.getId(), null);
            ensureUserManagesOnlyOneProject(dto.getUserId(), project.getId(), null);
            project.setManagerUserId(dto.getUserId());
            projectRepository.save(project);
        } else if (ROLE_EMPLOYEE.equalsIgnoreCase(dto.getRole())) {
            ensureUserIsNotActiveManager(dto.getUserId(), null);
        }

        // When user is allocated to a project, close any open bench entry for them.
        benchEntryRepository.findFirstByUserIdAndEndDateIsNull(dto.getUserId()).ifPresent(be -> {
            be.setEndDate(dto.getStartDate());
            benchEntryRepository.save(be);
        });

        Allocation entity = Allocation.builder()
                .project(project)
                .userId(dto.getUserId())
                .role(dto.getRole())
                .startDate(dto.getStartDate())
                .endDate(dto.getEndDate())
                .build();
        entity = allocationRepository.save(entity);
        return toDto(entity);
    }

    @Override
    public AllocationDto getById(Long id) {
        Allocation entity = allocationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Allocation not found with id: " + id));
        return toDto(entity);
    }

    @Override
    public List<AllocationDto> getByProject(Long projectId) {
        return allocationRepository.findByProject_Id(projectId).stream().map(this::toDto).collect(Collectors.toList());
    }

    @Override
    public List<AllocationDto> getByUser(Long userId) {
        List<AllocationDto> list = allocationRepository.findByUserId(userId).stream().map(this::toDto).collect(Collectors.toList());
        // Include projects where this user is manager (project.managerUserId) but may have no allocation row
        java.util.Set<Long> allocatedProjectIds = list.stream()
                .map(AllocationDto::getProjectId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        for (Project p : projectRepository.findByManagerUserId(userId)) {
            if (p.getId() != null && !allocatedProjectIds.contains(p.getId())) {
                list.add(AllocationDto.builder()
                        .id(0L)
                        .projectId(p.getId())
                        .userId(userId)
                        .role(ROLE_MANAGER)
                        .startDate(null)
                        .endDate(null)
                        .build());
            }
        }
        return list;
    }

    @Override
    public List<AllocationDto> getAll() {
        return allocationRepository.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AllocationDto update(Long id, AllocationDto dto, String bearerToken) {
        Allocation entity = allocationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Allocation not found with id: " + id));

        if (dto.getUserId() != null && !dto.getUserId().equals(entity.getUserId())) {
            if (!authServiceClient.userExists(dto.getUserId())) {
                throw new BusinessException("User not found with id: " + dto.getUserId() + ". Create the user first via POST /auth/users (ADMIN only).");
            }
        }

        Project project = entity.getProject();
        if (dto.getProjectId() != null && !dto.getProjectId().equals(project.getId())) {
            project = projectRepository.findById(dto.getProjectId())
                    .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + dto.getProjectId()));
            entity.setProject(project);
        }

        LocalDate newStart = dto.getStartDate() != null ? dto.getStartDate() : entity.getStartDate();
        LocalDate newEnd = dto.getEndDate() != null ? dto.getEndDate() : entity.getEndDate();
        Long effectiveUserId = dto.getUserId() != null ? dto.getUserId() : entity.getUserId();
        Long effectiveProjectId = (dto.getProjectId() != null ? dto.getProjectId() : project.getId());
        ensureNoOverlappingAllocationOnSameProject(effectiveUserId, effectiveProjectId, newStart, newEnd, id);

        if (ROLE_MANAGER.equalsIgnoreCase(dto.getRole()) != ROLE_MANAGER.equalsIgnoreCase(entity.getRole())) {
            if (ROLE_MANAGER.equalsIgnoreCase(dto.getRole())) {
                Long newManagerUserId = dto.getUserId() != null ? dto.getUserId() : entity.getUserId();
                ensureUserCanBeManager(newManagerUserId, bearerToken);
                ensureOneManagerPerProject(project.getId(), id);
                ensureUserManagesOnlyOneProject(newManagerUserId, project.getId(), id);
                project.setManagerUserId(newManagerUserId);
                projectRepository.save(project);
            } else if (ROLE_MANAGER.equalsIgnoreCase(entity.getRole()) && project.getManagerUserId() != null
                    && project.getManagerUserId().equals(entity.getUserId())) {
                project.setManagerUserId(null);
                projectRepository.save(project);
            }
        } else if (ROLE_MANAGER.equalsIgnoreCase(dto.getRole())) {
            if (dto.getUserId() != null) {
                ensureUserCanBeManager(dto.getUserId(), bearerToken);
            }
            ensureOneManagerPerProject(project.getId(), id);
            if (dto.getUserId() != null) {
                ensureUserManagesOnlyOneProject(dto.getUserId(), project.getId(), id);
                project.setManagerUserId(dto.getUserId());
                projectRepository.save(project);
            }
        } else if (ROLE_EMPLOYEE.equalsIgnoreCase(dto.getRole())) {
            ensureUserIsNotActiveManager(effectiveUserId, id);
        }

        if (dto.getUserId() != null) entity.setUserId(dto.getUserId());
        if (dto.getRole() != null) entity.setRole(dto.getRole());
        if (dto.getStartDate() != null) entity.setStartDate(dto.getStartDate());
        if (dto.getEndDate() != null) {
            entity.setEndDate(dto.getEndDate());
            if (ROLE_MANAGER.equalsIgnoreCase(entity.getRole()) && project.getManagerUserId() != null
                    && project.getManagerUserId().equals(entity.getUserId())) {
                project.setManagerUserId(null);
                projectRepository.save(project);
            }
            // When allocation ends, add user to bench (open bench entry).
            BenchEntry bench = BenchEntry.builder()
                    .userId(effectiveUserId)
                    .startDate(dto.getEndDate())
                    .endDate(null)
                    .build();
            benchEntryRepository.save(bench);
        }
        entity = allocationRepository.save(entity);
        return toDto(entity);
    }

    /**
     * Only an EMPLOYEE (userType) without ADMIN/HR role can be a project manager.
     * INTERN, HR, and ADMIN cannot be managers. After manager allocation ends (endDate set), they can be allocated elsewhere as employee or manager.
     */
    private void ensureUserCanBeManager(Long userId, String bearerToken) {
        if (userId == null) return;
        AuthUserSummaryDto user = authServiceClient.getUserById(userId, bearerToken);
        if (user == null) return;
        if ("INTERN".equalsIgnoreCase(user.getUserType())) {
            throw new BusinessException("Only an employee can be a manager of a project. User " + userId + " is an INTERN.");
        }
        List<String> roles = user.getRoles() != null ? user.getRoles() : emptyList();
        if (roles.stream().anyMatch(r -> "ADMIN".equalsIgnoreCase(r != null ? r.trim() : ""))) {
            throw new BusinessException("Only an employee can be a manager of a project. User " + userId + " has ADMIN role.");
        }
        if (roles.stream().anyMatch(r -> "HR".equalsIgnoreCase(r != null ? r.trim() : ""))) {
            throw new BusinessException("Only an employee can be a manager of a project. User " + userId + " has HR role.");
        }
    }

    /**
     * A user who is currently an active manager of a project cannot be allocated as EMPLOYEE to any other project.
     * After the manager allocation ends (endDate set), they can be allocated as employee or manager elsewhere.
     * @param excludeAllocationId when updating, the allocation being updated (so switching MANAGER→EMPLOYEE on same allocation is allowed).
     */
    private void ensureUserIsNotActiveManager(Long userId, Long excludeAllocationId) {
        if (userId == null) return;
        List<Allocation> activeManagerAllocs = allocationRepository.findByUserIdAndRoleAndEndDateIsNull(userId, ROLE_MANAGER);
        boolean isActiveManagerElsewhere = activeManagerAllocs.stream()
                .anyMatch(a -> excludeAllocationId == null || !a.getId().equals(excludeAllocationId));
        if (isActiveManagerElsewhere) {
            throw new BusinessException("User " + userId + " is currently a manager of a project. They cannot be allocated as employee to another project until their manager allocation ends (set endDate).");
        }
    }

    /**
     * No overlapping allocation for the same user on the SAME project: a user can be on multiple projects at once,
     * but cannot have two allocations to the same project with overlapping date ranges.
     * @param excludeAllocationId allocation to exclude (when updating).
     */
    private void ensureNoOverlappingAllocationOnSameProject(Long userId, Long projectId, LocalDate startDate, LocalDate endDate, Long excludeAllocationId) {
        LocalDate effectiveEnd = endDate != null ? endDate : LocalDate.MAX;
        List<Allocation> existingOnThisProject = allocationRepository.findByUserIdAndProject_Id(userId, projectId);
        boolean overlaps = existingOnThisProject.stream()
                .anyMatch(a -> (excludeAllocationId == null || !a.getId().equals(excludeAllocationId))
                        && rangesOverlap(startDate, effectiveEnd, a.getStartDate(), a.getEndDate() != null ? a.getEndDate() : LocalDate.MAX));
        if (overlaps) {
            throw new BusinessException("User already has an allocation to this project overlapping this date range. No overlapping allocations allowed on the same project.");
        }
    }

    private static boolean rangesOverlap(LocalDate s1, LocalDate e1, LocalDate s2, LocalDate e2) {
        return !s1.isAfter(e2) && !e1.isBefore(s2);
    }

    /**
     * One manager per project: no other allocation for this project may have role MANAGER with endDate null.
     * @param excludeAllocationId allocation to exclude (when updating).
     */
    private void ensureOneManagerPerProject(Long projectId, Long excludeAllocationId) {
        List<Allocation> existingManagers = allocationRepository.findByProject_IdAndRole(projectId, ROLE_MANAGER);
        boolean hasActiveManager = existingManagers.stream()
                .anyMatch(a -> (excludeAllocationId == null || !a.getId().equals(excludeAllocationId))
                        && a.getEndDate() == null);
        if (hasActiveManager) {
            throw new BusinessException("Project already has a manager. One manager per project allowed. End the current manager's allocation (set endDate) before assigning a new manager.");
        }
    }

    /**
     * One manager can manage only one project: user must not be manager of another project (via project.managerUserId or active MANAGER allocation).
     * @param userId user to assign as manager
     * @param forProjectId project we are assigning them to (exclude from check)
     * @param excludeAllocationId allocation to exclude when updating
     */
    private void ensureUserManagesOnlyOneProject(Long userId, Long forProjectId, Long excludeAllocationId) {
        List<Project> otherProjectsWithThisManager = projectRepository.findByManagerUserId(userId).stream()
                .filter(p -> !p.getId().equals(forProjectId))
                .toList();
        if (!otherProjectsWithThisManager.isEmpty()) {
            throw new BusinessException("User " + userId + " is already manager of another project. One manager can manage only one project at a time.");
        }
        List<Allocation> activeManagerAllocations = allocationRepository.findByUserIdAndRoleAndEndDateIsNull(userId, ROLE_MANAGER);
        boolean managesOtherProject = activeManagerAllocations.stream()
                .anyMatch(a -> (excludeAllocationId == null || !a.getId().equals(excludeAllocationId))
                        && !a.getProject().getId().equals(forProjectId));
        if (managesOtherProject) {
            throw new BusinessException("User " + userId + " is already manager of another project. One manager can manage only one project at a time.");
        }
    }

    private AllocationDto toDto(Allocation e) {
        return AllocationDto.builder()
                .id(e.getId())
                .projectId(e.getProject().getId())
                .userId(e.getUserId())
                .role(e.getRole())
                .startDate(e.getStartDate())
                .endDate(e.getEndDate())
                .build();
    }
}
