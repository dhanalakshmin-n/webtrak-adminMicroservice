package com.webtrak.admin.repository;

import com.webtrak.admin.entity.BenchEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BenchEntryRepository extends JpaRepository<BenchEntry, Long> {

    List<BenchEntry> findByUserId(Long userId);

    /** Open bench entry (endDate null) for a user, if any. */
    Optional<BenchEntry> findFirstByUserIdAndEndDateIsNull(Long userId);
}
