package com.ZapHire.ZapHire_backend.repository;

import com.ZapHire.ZapHire_backend.entity.Application;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {

    // Non-paginated (keep for internal use)
    List<Application> findByApplicantId(Long applicantId);
    List<Application> findByJobPostingId(Long jobPostingId);
    Optional<Application> findByJobPostingIdAndApplicantId(Long jobId, Long applicantId);
    boolean existsByJobPostingIdAndApplicantId(Long jobId, Long applicantId);
    boolean existsByJobPostingId(Long jobPostingId);

    // ✅ Paginated versions
    Page<Application> findByApplicantId(Long applicantId, Pageable pageable);
    Page<Application> findByJobPostingId(Long jobPostingId, Pageable pageable);

    // ✅ Ranked applicants paginated (sorted by score)
    Page<Application> findByJobPostingIdAndScreeningScoreIsNotNull(
            Long jobPostingId, Pageable pageable);
}