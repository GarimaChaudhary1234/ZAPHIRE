package com.ZapHire.ZapHire_backend.service;

import com.ZapHire.ZapHire_backend.dto.JobPostingRequest;
import com.ZapHire.ZapHire_backend.dto.JobPostingResponse;
import com.ZapHire.ZapHire_backend.dto.PageResponse;
import com.ZapHire.ZapHire_backend.entity.JobPosting;
import com.ZapHire.ZapHire_backend.entity.User;
import com.ZapHire.ZapHire_backend.enums.JobStatus;
import com.ZapHire.ZapHire_backend.exception.JobClosedException;
import com.ZapHire.ZapHire_backend.exception.ResourceNotFoundException;
import com.ZapHire.ZapHire_backend.exception.ResourceNotFoundException;
import com.ZapHire.ZapHire_backend.repository.ApplicationRepository;
import com.ZapHire.ZapHire_backend.repository.JobPostingRepository;
import com.ZapHire.ZapHire_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class JobPostingService {

    private final JobPostingRepository jobPostingRepository;
    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final AuditLogService auditLogService;

    // ✅ Create job
    public JobPostingResponse createJob(JobPostingRequest request, String adminEmail) {
        User admin = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found"));

        JobPosting job = JobPosting.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .department(request.getDepartment())
                .location(request.getLocation())
                .experienceRequired(request.getExperienceRequired())
                .skillsRequired(request.getSkillsRequired())
                .jobType(request.getJobType())
                .status(JobStatus.OPEN)
                .postedBy(admin)
                .build();

        JobPosting saved = jobPostingRepository.save(job);  // ✅ capture saved

        auditLogService.logJobCreated(saved.getId(), saved.getTitle(), adminEmail); // ✅ log after save

        return mapToResponse(saved);
    }

    // ✅ Update job
    public JobPostingResponse updateJob(Long jobId, JobPostingRequest request) {
        JobPosting job = jobPostingRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Job not found with id: " + jobId));

        job.setTitle(request.getTitle());
        job.setDescription(request.getDescription());
        job.setDepartment(request.getDepartment());
        job.setLocation(request.getLocation());
        job.setExperienceRequired(request.getExperienceRequired());
        job.setSkillsRequired(request.getSkillsRequired());
        job.setJobType(request.getJobType());

        return mapToResponse(jobPostingRepository.save(job));
    }

    // ✅ Close job
    public JobPostingResponse closeJob(Long jobId) {
        JobPosting job = jobPostingRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Job not found with id: " + jobId));

        if (job.getStatus() == JobStatus.CLOSED) {
            throw new JobClosedException("Job is already closed");
        }

        job.setStatus(JobStatus.CLOSED);

        JobPosting saved = jobPostingRepository.save(job);  // ✅ capture saved

        auditLogService.logJobClosed(saved.getId(), saved.getTitle(), "admin"); // ✅ log after save

        return mapToResponse(saved);
    }

    // ✅ Delete job
    public void deleteJob(Long jobId) {
        JobPosting job = jobPostingRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Job not found with id: " + jobId));

        if (applicationRepository.existsByJobPostingId(jobId)) {
            throw new IllegalArgumentException(
                    "Cannot delete job with existing applications. Close it instead.");
        }

        jobPostingRepository.deleteById(jobId);

        auditLogService.logJobDeleted(jobId, "admin"); // ✅ log after delete
        log.info("Job deleted successfully: {}", jobId);
    }

    // ✅ Get open jobs — PAGINATED with optional keyword search
    public PageResponse<JobPostingResponse> getAllOpenJobs(
            int page, int size, String keyword) {

        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<JobPosting> jobPage;

        if (keyword != null && !keyword.isBlank()) {
            jobPage = jobPostingRepository.searchByKeyword(
                    JobStatus.OPEN, keyword, pageable);
        } else {
            jobPage = jobPostingRepository.findByStatus(JobStatus.OPEN, pageable);
        }

        return PageResponse.of(jobPage.map(this::mapToResponse));
    }

    // ✅ Get all jobs — PAGINATED (Admin)
    public PageResponse<JobPostingResponse> getAllJobs(int page, int size) {
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "createdAt"));

        return PageResponse.of(
                jobPostingRepository.findAll(pageable).map(this::mapToResponse));
    }

    // ✅ Single job detail
    public JobPostingResponse getJobById(Long jobId) {
        return mapToResponse(jobPostingRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Job not found with id: " + jobId)));
    }

    private JobPostingResponse mapToResponse(JobPosting job) {
        return JobPostingResponse.builder()
                .id(job.getId())
                .title(job.getTitle())
                .description(job.getDescription())
                .department(job.getDepartment())
                .location(job.getLocation())
                .experienceRequired(job.getExperienceRequired())
                .skillsRequired(job.getSkillsRequired())
                .jobType(job.getJobType())
                .status(job.getStatus())
                .postedBy(job.getPostedBy().getName())
                .createdAt(job.getCreatedAt())
                .build();
    }
}