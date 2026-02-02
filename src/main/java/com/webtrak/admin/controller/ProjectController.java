package com.webtrak.admin.controller;

import com.webtrak.admin.dto.ProjectDto;
import com.webtrak.admin.security.CurrentUser;
import com.webtrak.admin.service.ProjectService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Projects: ADMIN and HR can create/update. All roles can view according to access: ADMIN/HR all; MANAGER managed; EMPLOYEE allocated.
 */
@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;
    private final com.webtrak.admin.repository.ProjectRepository projectRepository;
    private final com.webtrak.admin.repository.AllocationRepository allocationRepository;

    private static String bearerToken(HttpServletRequest request) {
        Object token = request.getAttribute("JWT_TOKEN");
        return token != null ? token.toString() : null;
    }

    /** ADMIN or HR only. Create project (organizational setup). Intern cannot be set as manager. */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
    public ResponseEntity<ProjectDto> create(@Valid @RequestBody ProjectDto dto, HttpServletRequest request) {
        ProjectDto created = projectService.create(dto, bearerToken(request));
        return ResponseEntity.ok(created);
    }

    /** MANAGER only. Projects managed by the current user. Declared before /{id} so "managed-by-me" is not matched as id. */
    @GetMapping("/managed-by-me")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<List<ProjectDto>> getManagedByMe() {
        Long callerId = CurrentUser.getUserId().orElseThrow(() -> new SecurityException("Not authenticated"));
        List<ProjectDto> list = projectService.getManagedByManager(callerId);
        return ResponseEntity.ok(list);
    }

    /** EMPLOYEE only. Projects the current user is assigned (allocated) to. */
    @GetMapping("/assigned-to-me")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<List<ProjectDto>> getAssignedToMe() {
        Long callerId = CurrentUser.getUserId().orElseThrow(() -> new SecurityException("Not authenticated"));
        List<ProjectDto> list = projectService.getProjectsForUser(callerId);
        return ResponseEntity.ok(list);
    }

    /** ADMIN/HR: any project. MANAGER: only if they manage it. EMPLOYEE: only if allocated to it. */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR') or hasRole('MANAGER') or hasRole('EMPLOYEE')")
    public ResponseEntity<ProjectDto> getById(@PathVariable Long id) {
        Long callerId = CurrentUser.getUserId().orElseThrow(() -> new SecurityException("Not authenticated"));
        if (CurrentUser.hasRole("ADMIN") || CurrentUser.hasRole("HR")) {
            return ResponseEntity.ok(projectService.getById(id));
        }
        if (CurrentUser.hasRole("MANAGER")) {
            com.webtrak.admin.entity.Project p = projectRepository.findById(id)
                    .orElseThrow(() -> new com.webtrak.admin.exception.ResourceNotFoundException("Project not found with id: " + id));
            if (p.getManagerUserId() == null || !p.getManagerUserId().equals(callerId)) {
                throw new org.springframework.security.access.AccessDeniedException("You can view only projects you manage.");
            }
            return ResponseEntity.ok(projectService.getById(id));
        }
        if (CurrentUser.hasRole("EMPLOYEE")) {
            boolean allocated = allocationRepository.findByUserId(callerId).stream()
                    .anyMatch(a -> a.getProject() != null && a.getProject().getId().equals(id));
            if (!allocated) {
                throw new org.springframework.security.access.AccessDeniedException("You can view only projects you are allocated to.");
            }
            return ResponseEntity.ok(projectService.getById(id));
        }
        throw new org.springframework.security.access.AccessDeniedException("Access denied.");
    }

    /** ADMIN/HR: all projects. MANAGER: managed-by-me. EMPLOYEE: projects they are allocated to. */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR') or hasRole('MANAGER') or hasRole('EMPLOYEE')")
    public ResponseEntity<List<ProjectDto>> getAll() {
        Long callerId = CurrentUser.getUserId().orElseThrow(() -> new SecurityException("Not authenticated"));
        if (CurrentUser.hasRole("ADMIN") || CurrentUser.hasRole("HR")) {
            return ResponseEntity.ok(projectService.getAll());
        }
        if (CurrentUser.hasRole("MANAGER")) {
            return ResponseEntity.ok(projectService.getManagedByManager(callerId));
        }
        if (CurrentUser.hasRole("EMPLOYEE")) {
            return ResponseEntity.ok(projectService.getProjectsForUser(callerId));
        }
        throw new org.springframework.security.access.AccessDeniedException("Access denied.");
    }

    /** ADMIN or HR only. Update project. Intern cannot be set as manager. */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
    public ResponseEntity<ProjectDto> update(@PathVariable Long id, @Valid @RequestBody ProjectDto dto, HttpServletRequest request) {
        ProjectDto updated = projectService.update(id, dto, bearerToken(request));
        return ResponseEntity.ok(updated);
    }
}
