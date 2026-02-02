package com.webtrak.admin.repository;

import com.webtrak.admin.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    Optional<Project> findByNameIgnoreCase(String name);

    /** Projects that have this user as manager (for one-manager-one-project rule). */
    List<Project> findByManagerUserId(Long managerUserId);
}
