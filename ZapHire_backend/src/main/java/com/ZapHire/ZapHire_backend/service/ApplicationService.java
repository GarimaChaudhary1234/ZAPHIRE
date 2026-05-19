package com.ZapHire.ZapHire_backend.service;
import com.ZapHire.ZapHire_backend.dto.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.ZapHire.ZapHire_backend.dto.*;
import com.ZapHire.ZapHire_backend.entity.Application;
import com.ZapHire.ZapHire_backend.entity.JobPosting;
import com.ZapHire.ZapHire_backend.entity.User;
import com.ZapHire.ZapHire_backend.enums.ApplicationStatus;
import com.ZapHire.ZapHire_backend.enums.JobStatus;
import com.ZapHire.ZapHire_backend.exception.*;
import com.ZapHire.ZapHire_backend.repository.ApplicationRepository;
import com.ZapHire.ZapHire_backend.repository.JobPostingRepository;
import com.ZapHire.ZapHire_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.ZapHire.ZapHire_backend.screening.ResumeScreeningService;
import com.ZapHire.ZapHire_backend.enums.ScreeningStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class ApplicationService {

    private final ApplicationRepository    applicationRepository;
    private final JobPostingRepository     jobPostingRepository;
    private final UserRepository           userRepository;
    private final FileStorageService       fileStorageService;
    private final ResumeScreeningService screeningService;
    private final ObjectMapper objectMapper;
    private final AuditLogService auditLogService;

    public ApplicationResponse applyForJob(Long jobId,
                                           ApplyRequest request,
                                           MultipartFile resumeFile,
                                           String applicantEmail) {
        User applicant = userRepository.findByEmail(applicantEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        JobPosting job = jobPostingRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + jobId));

        if (job.getStatus() != JobStatus.OPEN) {
            throw new JobClosedException("This job is no longer accepting applications"); // → 400
        }

        if (applicationRepository.existsByJobPostingIdAndApplicantId(jobId, applicant.getId())) {
            throw new DuplicateApplicationException("You have already applied for this job"); // → 409
        }

        if ((resumeFile == null || resumeFile.isEmpty()) &&
                (request.getLinkedInProfileUrl() == null ||
                        request.getLinkedInProfileUrl().isBlank())) {
            throw new InvalidFileException(
                    "Please upload a resume (PDF/DOC/DOCX) or provide LinkedIn URL"); // → 400
        }



        // ✅ Store file if provided
        String resumePath = null;
        if (resumeFile != null && !resumeFile.isEmpty()) {
            resumePath = fileStorageService.storeResume(resumeFile, applicantEmail);
        }

        Application application = Application.builder()
                .jobPosting(job)
                .applicant(applicant)
                // Personal Info
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .city(request.getCity())
                .linkedInUrl(request.getLinkedInUrl())
                .portfolioUrl(request.getPortfolioUrl())
                // Education
                .highestDegree(request.getHighestDegree())
                .collegeName(request.getCollegeName())
                .graduationYear(request.getGraduationYear())
                // Work Experience
                .currentCompany(request.getCurrentCompany())
                .currentRole(request.getCurrentRole())
                .totalExperience(request.getTotalExperience())
                // Skills
                .skills(request.getSkills())
                // Availability
                .noticePeriod(request.getNoticePeriod())
                .expectedSalary(request.getExpectedSalary())
                .workMode(request.getWorkMode())
                // Resume
                .coverLetter(request.getCoverLetter())
                .resumePath(resumePath)
                .linkedInProfileUrl(request.getLinkedInProfileUrl())
                .status(ApplicationStatus.APPLIED)
                .screeningStatus(ScreeningStatus.PENDING)
                .build();
        Application saved = applicationRepository.save(application);

        // ✅ Run screening if resume file was uploaded
        if (resumePath != null) {
            try {
                ScreeningResult result = screeningService.screen(resumePath, job);

                saved.setScreeningScore(result.getTotalScore());
                saved.setScoreBreakdown(objectMapper.writeValueAsString(result));
                saved.setScreeningStatus(ScreeningStatus.COMPLETED);

                applicationRepository.save(saved);

                log.info("Screening completed for application {} — Score: {} Grade: {}",
                        saved.getId(), result.getTotalScore(), result.getGrade());

            } catch (Exception e) {
                log.error("Screening failed for application {}", saved.getId(), e);
                saved.setScreeningStatus(ScreeningStatus.FAILED);
                applicationRepository.save(saved);
            }
        } else {
            // LinkedIn URL provided — no file to screen
            saved.setScreeningStatus(ScreeningStatus.FAILED);
            applicationRepository.save(saved);
        }
        auditLogService.logApplicationSubmitted(
                saved.getId(), jobId, applicantEmail);

        return mapToResponse(applicationRepository.save(application));
    }

    public List<ApplicationResponse> getMyApplications(String applicantEmail) {
        User applicant = userRepository.findByEmail(applicantEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        return applicationRepository.findByApplicantId(applicant.getId())
                .stream().map(this::mapToResponse).toList();
    }

    public ApplicationResponse withdrawApplication(Long applicationId,
                                                   String applicantEmail) {
        User applicant = userRepository.findByEmail(applicantEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        if (!application.getApplicant().getId().equals(applicant.getId())) {
            throw new UnauthorizedActionException("You can only withdraw your own applications"); // → 403
        }

        if (application.getStatus() == ApplicationStatus.WITHDRAWN) {
            throw new IllegalArgumentException("Application is already withdrawn"); // → 400
        }

        if (application.getStatus() == ApplicationStatus.HIRED ||
                application.getStatus() == ApplicationStatus.REJECTED) {
            throw new IllegalArgumentException("Cannot withdraw a finalized application"); // → 400
        }


            application.setStatus(ApplicationStatus.WITHDRAWN);
            Application saved = applicationRepository.save(application);

            auditLogService.logApplicationWithdrawn(applicationId, applicantEmail); // ✅ log after save

            return mapToResponse(saved);
    }

    public List<ApplicationResponse> getApplicantsForJob(Long jobId) {
        return applicationRepository.findByJobPostingId(jobId)
                .stream().map(this::mapToResponse).toList();
    }

    public ApplicationResponse updateApplicationStatus(
            Long applicationId,
            UpdateApplicationStatusRequest request) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        ApplicationStatus oldStatus = application.getStatus();
        application.setStatus(request.getStatus());
        application.setAdminRemarks(request.getAdminRemarks());
        Application saved =applicationRepository.save(application);

        auditLogService.logApplicationStatusChanged(
                applicationId,
                oldStatus.name(),
                request.getStatus().name(),
                "admin");

        return mapToResponse(saved);
    }

    private ApplicationResponse mapToResponse(Application app) {
        ScreeningResult breakdown = null;
        if (app.getScoreBreakdown() != null) {
            try {
                breakdown = objectMapper.readValue(
                        app.getScoreBreakdown(), ScreeningResult.class);
            } catch (Exception e) {
                log.warn("Could not parse score breakdown for app {}", app.getId());
            }
        }
        return ApplicationResponse.builder()
                .id(app.getId())
                .jobId(app.getJobPosting().getId())
                .jobTitle(app.getJobPosting().getTitle())
                .jobLocation(app.getJobPosting().getLocation())
                .jobDepartment(app.getJobPosting().getDepartment())
                // Personal Info
                .firstName(app.getFirstName())
                .lastName(app.getLastName())
                .email(app.getEmail())
                .phone(app.getPhone())
                .city(app.getCity())
                .linkedInUrl(app.getLinkedInUrl())
                .portfolioUrl(app.getPortfolioUrl())
                // Education
                .highestDegree(app.getHighestDegree())
                .collegeName(app.getCollegeName())
                .graduationYear(app.getGraduationYear())
                // Work Experience
                .currentCompany(app.getCurrentCompany())
                .currentRole(app.getCurrentRole())
                .totalExperience(app.getTotalExperience())
                // Skills
                .skills(app.getSkills())
                // Availability
                .noticePeriod(app.getNoticePeriod())
                .expectedSalary(app.getExpectedSalary())
                .workMode(app.getWorkMode())
                // Resume
                .coverLetter(app.getCoverLetter())
                .resumePath(app.getResumePath())
                .linkedInProfileUrl(app.getLinkedInProfileUrl())
                // Status
                .status(app.getStatus())
                .adminRemarks(app.getAdminRemarks())
                .appliedAt(app.getAppliedAt())
                .screeningScore(app.getScreeningScore())
                .screeningStatus(app.getScreeningStatus())
                .grade(breakdown != null ? breakdown.getGrade() : null)
                .recommendation(breakdown != null ? breakdown.getRecommendation() : null)
                .matchedSkills(breakdown != null ? breakdown.getMatchedSkills() : null)
                .missingSkills(breakdown != null ? breakdown.getMissingSkills() : null)
                .build();
    }

    // ✅ Admin deletes an application
    public void deleteApplication(Long applicationId) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Application not found with id: " + applicationId));

        applicationRepository.deleteById(applicationId);
        log.info("Application deleted by admin: {}", applicationId);
    }
    // ✅ Job Seeker views their own applications — PAGINATED
    public PageResponse<ApplicationResponse> getMyApplications(
            String applicantEmail, int page, int size) {

        User applicant = userRepository.findByEmail(applicantEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "appliedAt"));

        Page<Application> appPage = applicationRepository
                .findByApplicantId(applicant.getId(), pageable);

        return PageResponse.of(appPage.map(this::mapToResponse));
    }

    // ✅ Admin views all applicants for a job — PAGINATED
    public PageResponse<ApplicationResponse> getApplicantsForJob(
            Long jobId, int page, int size) {

        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "appliedAt"));

        Page<Application> appPage = applicationRepository
                .findByJobPostingId(jobId, pageable);

        return PageResponse.of(appPage.map(this::mapToResponse));
    }

    // ✅ Admin views ranked applicants — PAGINATED sorted by score
    public PageResponse<ApplicationResponse> getRankedApplicants(
            Long jobId, int page, int size) {

        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "screeningScore"));

        Page<Application> appPage = applicationRepository
                .findByJobPostingIdAndScreeningScoreIsNotNull(jobId, pageable);

        return PageResponse.of(appPage.map(this::mapToResponse));
    }
}