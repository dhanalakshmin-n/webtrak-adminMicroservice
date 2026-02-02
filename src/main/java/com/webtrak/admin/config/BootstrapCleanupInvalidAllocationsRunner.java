package com.webtrak.admin.config;

import com.webtrak.admin.client.AuthServiceClient;
import com.webtrak.admin.entity.Allocation;
import com.webtrak.admin.entity.Project;
import com.webtrak.admin.repository.AllocationRepository;
import com.webtrak.admin.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * On startup, remove allocations whose userId no longer exists in auth.
 * This fixes inconsistent data (e.g. user 2 deleted from auth but still appears as manager in allocations).
 * Runs before project cleanup so project.managerUserId can be cleared in the next runner.
 */
@Component
@Order(0)
@RequiredArgsConstructor
public class BootstrapCleanupInvalidAllocationsRunner implements ApplicationRunner {

    private final AllocationRepository allocationRepository;
    private final ProjectRepository projectRepository;
    private final AuthServiceClient authServiceClient;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<Allocation> all = allocationRepository.findAll();
        for (Allocation a : all) {
            try {
                if (!authServiceClient.userExists(a.getUserId())) {
                    Project project = a.getProject();
                    if (project.getManagerUserId() != null && project.getManagerUserId().equals(a.getUserId())) {
                        project.setManagerUserId(null);
                        projectRepository.save(project);
                    }
                    allocationRepository.delete(a);
                }
            } catch (Exception ignored) {
                // Auth service may be down; skip cleanup for this allocation
            }
        }
    }
}
