package com.webtrak.admin.controller;

import com.webtrak.admin.dto.AllocationDto;
import com.webtrak.admin.entity.Project;
import com.webtrak.admin.exception.ResourceNotFoundException;
import com.webtrak.admin.repository.ProjectRepository;
import com.webtrak.admin.security.CurrentUser;
import com.webtrak.admin.service.AllocationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * Allocation: ADMIN and HR can read; MANAGER can read own allocations and allocations for projects they manage.
 * Only HR can create/update/end.
 */
@RestController
@RequestMapping("/api/allocations")
@RequiredArgsConstructor
public class AllocationController {

    private final AllocationService allocationService;
    private final ProjectRepository projectRepository;

    private static String bearerToken(HttpServletRequest request) {
        Object token = request.getAttribute("JWT_TOKEN");
        return token != null ? token.toString() : null;
    }

    /** HR only. Create allocation; assign project manager via role MANAGER. */
    @PostMapping
    @PreAuthorize("hasRole('HR')")
    public ResponseEntity<AllocationDto> create(@Valid @RequestBody AllocationDto dto, HttpServletRequest request) {
        AllocationDto created = allocationService.create(dto, bearerToken(request));
        return ResponseEntity.ok(created);
    }

    /** Read: ADMIN, HR; MANAGER not allowed for list all. */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
    public ResponseEntity<List<AllocationDto>> getAll() {
        return ResponseEntity.ok(allocationService.getAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
    public ResponseEntity<AllocationDto> getById(@PathVariable Long id) {
        AllocationDto dto = allocationService.getById(id);
        return ResponseEntity.ok(dto);
    }

    /** ADMIN, HR: any project. MANAGER: only projects they manage (project.managerUserId == caller). */
    @GetMapping("/project/{projectId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR') or hasRole('MANAGER')")
    public ResponseEntity<List<AllocationDto>> getByProject(@PathVariable Long projectId) {
        if (CurrentUser.hasRole("MANAGER")) {
            Long callerId = CurrentUser.getUserId().orElseThrow(() -> new AccessDeniedException("Not authenticated"));
            Project project = projectRepository.findById(projectId)
                    .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));
            if (project.getManagerUserId() == null || !project.getManagerUserId().equals(callerId)) {
                throw new AccessDeniedException("You can view allocations only for projects you manage.");
            }
        }
        List<AllocationDto> list = allocationService.getByProject(projectId);
        return ResponseEntity.ok(list);
    }

    /** ADMIN, HR: any user. MANAGER, EMPLOYEE: only own (userId == caller). */
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR') or hasRole('MANAGER') or hasRole('EMPLOYEE')")
    public ResponseEntity<List<AllocationDto>> getByUser(@PathVariable Long userId) {
        Long callerId = CurrentUser.getUserId().orElseThrow(() -> new AccessDeniedException("Not authenticated"));
        if (CurrentUser.hasRole("MANAGER") || CurrentUser.hasRole("EMPLOYEE")) {
            if (!userId.equals(callerId)) {
                throw new AccessDeniedException("You can view only your own allocations.");
            }
        }
        List<AllocationDto> list = allocationService.getByUser(userId);
        return ResponseEntity.ok(list);
    }

    /** HR only. Update or end allocation (set endDate to end). */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('HR')")
    public ResponseEntity<AllocationDto> update(@PathVariable Long id, @Valid @RequestBody AllocationDto dto, HttpServletRequest request) {
        AllocationDto updated = allocationService.update(id, dto, bearerToken(request));
        return ResponseEntity.ok(updated);
    }
}
