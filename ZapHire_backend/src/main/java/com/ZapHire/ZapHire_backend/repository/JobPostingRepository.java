package com.ZapHire.ZapHire_backend.repository;

import com.ZapHire.ZapHire_backend.entity.JobPosting;
import com.ZapHire.ZapHire_backend.enums.JobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {

    // Non-paginated (keep for internal use)
    List<JobPosting> findByStatus(JobStatus status);
    List<JobPosting> findByPostedById(Long adminId);

    // ✅ Paginated versions
    Page<JobPosting> findByStatus(JobStatus status, Pageable pageable);
    Page<JobPosting> findAll(Pageable pageable);

    // ✅ Search by keyword in title or description
    @Query("SELECT j FROM JobPosting j WHERE j.status = :status AND " +
            "(LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(j.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(j.location) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<JobPosting> searchByKeyword(
            @Param("status") JobStatus status,
            @Param("keyword") String keyword,
            Pageable pageable);
}