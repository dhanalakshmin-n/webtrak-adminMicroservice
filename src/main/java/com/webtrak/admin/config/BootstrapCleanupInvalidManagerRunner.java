package com.webtrak.admin.config;

import com.webtrak.admin.client.AuthServiceClient;
import com.webtrak.admin.entity.Project;
import com.webtrak.admin.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * On startup, clear managerUserId on projects where the user no longer exists in auth.
 * This fixes invalid references (e.g. user 1 deleted or never existed).
 */
@Component
@Order(1)
@RequiredArgsConstructor
public class BootstrapCleanupInvalidManagerRunner implements ApplicationRunner {

    private final ProjectRepository projectRepository;
    private final AuthServiceClient authServiceClient;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<Project> withManager = projectRepository.findAll().stream()
                .filter(p -> p.getManagerUserId() != null)
                .toList();
        for (Project p : withManager) {
            try {
                if (!authServiceClient.userExists(p.getManagerUserId())) {
                    p.setManagerUserId(null);
                    projectRepository.save(p);
                }
            } catch (Exception ignored) {
                // Auth service may be down; skip cleanup for this project
            }
        }
    }
}
