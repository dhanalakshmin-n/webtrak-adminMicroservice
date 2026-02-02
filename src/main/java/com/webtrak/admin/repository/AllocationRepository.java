package com.webtrak.admin.repository;

import com.webtrak.admin.entity.Allocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AllocationRepository extends JpaRepository<Allocation, Long> {

    List<Allocation> findByProject_Id(Long projectId);

    List<Allocation> findByUserId(Long userId);

    /** For one-manager-per-project: find allocations with role MANAGER for a project. */
    List<Allocation> findByProject_IdAndRole(Long projectId, String role);

    /** Allocations that have ended (used for bench backfill). */
    List<Allocation> findByEndDateIsNotNull();

    /** Active manager allocations (role MANAGER, no endDate) for a user (for one-manager-one-project). */
    List<Allocation> findByUserIdAndRoleAndEndDateIsNull(Long userId, String role);

    /** Allocations for a user on a specific project (for no-overlap-on-same-project rule). */
    List<Allocation> findByUserIdAndProject_Id(Long userId, Long projectId);
}
