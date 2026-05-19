package com.ZapHire.ZapHire_backend.controller;

import com.ZapHire.ZapHire_backend.dto.*;
import com.ZapHire.ZapHire_backend.entity.Application;
import com.ZapHire.ZapHire_backend.exception.InvalidFileException;
import com.ZapHire.ZapHire_backend.exception.ResourceNotFoundException;
import com.ZapHire.ZapHire_backend.repository.ApplicationRepository;
import com.ZapHire.ZapHire_backend.service.ApplicationService;
import com.ZapHire.ZapHire_backend.service.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/applications")
@RequiredArgsConstructor
@Slf4j
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Applications", description = "Job Application APIs")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final ApplicationRepository applicationRepository;
    private final FileStorageService fileStorageService;

    // ─── Job Seeker: Apply ────────────────────────────────────────────────────
    @Operation(summary = "Apply for a job — full form like Google/Amazon Careers")
    @PostMapping(value = "/apply/{jobId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('ROLE_JOB_SEEKER')")
    public ResponseEntity<ApiResponse<ApplicationResponse>> apply(
            @PathVariable Long jobId,
            @RequestParam("firstName")                        String firstName,
            @RequestParam("lastName")                         String lastName,
            @RequestParam("email")                            String email,
            @RequestParam("phone")                            String phone,
            @RequestParam(value = "city",          required = false) String city,
            @RequestParam(value = "linkedInUrl",   required = false) String linkedInUrl,
            @RequestParam(value = "portfolioUrl",  required = false) String portfolioUrl,
            @RequestParam("highestDegree")                    String highestDegree,
            @RequestParam("collegeName")                      String collegeName,
            @RequestParam("graduationYear")                   String graduationYear,
            @RequestParam(value = "currentCompany", required = false) String currentCompany,
            @RequestParam(value = "currentRole",    required = false) String currentRole,
            @RequestParam("totalExperience")                  String totalExperience,
            @RequestParam("skills")                           String skills,
            @RequestParam("noticePeriod")                     String noticePeriod,
            @RequestParam("expectedSalary")                   String expectedSalary,
            @RequestParam("workMode")                         String workMode,
            @RequestParam(value = "coverLetter",   required = false) String coverLetter,
            @RequestParam(value = "resume",        required = false) MultipartFile resume,
            @RequestParam(value = "linkedInProfileUrl", required = false) String linkedInProfileUrl,
            Authentication authentication) {

        ApplyRequest request = new ApplyRequest();
        request.setFirstName(firstName);
        request.setLastName(lastName);
        request.setEmail(email);
        request.setPhone(phone);
        request.setCity(city);
        request.setLinkedInUrl(linkedInUrl);
        request.setPortfolioUrl(portfolioUrl);
        request.setHighestDegree(highestDegree);
        request.setCollegeName(collegeName);
        request.setGraduationYear(graduationYear);
        request.setCurrentCompany(currentCompany);
        request.setCurrentRole(currentRole);
        request.setTotalExperience(totalExperience);
        request.setSkills(skills);
        request.setNoticePeriod(noticePeriod);
        request.setExpectedSalary(expectedSalary);
        request.setWorkMode(workMode);
        request.setCoverLetter(coverLetter);
        request.setLinkedInProfileUrl(linkedInProfileUrl);

        ApplicationResponse response = applicationService.applyForJob(
                jobId, request, resume, authentication.getName());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Application submitted successfully", response));
    }

    // ─── Job Seeker: View my applications (paginated) ─────────────────────────
    @Operation(summary = "View my applications with pagination (Job Seeker only)")
    @GetMapping("/my")
    @PreAuthorize("hasAuthority('ROLE_JOB_SEEKER')")
    public ResponseEntity<ApiResponse<PageResponse<ApplicationResponse>>> myApplications(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {

        return ResponseEntity.ok(ApiResponse.success("Your applications",
                applicationService.getMyApplications(
                        authentication.getName(), page, size)));
    }

    // ─── Job Seeker: Withdraw ─────────────────────────────────────────────────
    @Operation(summary = "Withdraw my application (Job Seeker only)")
    @PatchMapping("/{applicationId}/withdraw")
    @PreAuthorize("hasAuthority('ROLE_JOB_SEEKER')")
    public ResponseEntity<ApiResponse<ApplicationResponse>> withdraw(
            @PathVariable Long applicationId,
            Authentication authentication) {

        return ResponseEntity.ok(ApiResponse.success("Application withdrawn",
                applicationService.withdrawApplication(
                        applicationId, authentication.getName())));
    }

    // ─── Admin: View all applicants for a job (paginated) ─────────────────────
    @Operation(summary = "View all applicants for a job with pagination (Admin only)")
    @GetMapping("/job/{jobId}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<ApplicationResponse>>> getApplicants(
            @PathVariable Long jobId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(ApiResponse.success("Applicants fetched",
                applicationService.getApplicantsForJob(jobId, page, size)));
    }

    // ─── Admin: Ranked applicants (paginated) ─────────────────────────────────
    @Operation(summary = "Get ranked applicants sorted by score (Admin only)")
    @GetMapping("/job/{jobId}/ranked")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<ApplicationResponse>>> getRankedApplicants(
            @PathVariable Long jobId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(ApiResponse.success("Ranked applicants",
                applicationService.getRankedApplicants(jobId, page, size)));
    }

    // ─── Admin: Update status ─────────────────────────────────────────────────
    @Operation(summary = "Update application status (Admin only)")
    @PatchMapping("/{applicationId}/status")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<ApiResponse<ApplicationResponse>> updateStatus(
            @PathVariable Long applicationId,
            @Valid @RequestBody UpdateApplicationStatusRequest request) {

        return ResponseEntity.ok(ApiResponse.success("Status updated",
                applicationService.updateApplicationStatus(applicationId, request)));
    }

    // ─── Admin: Delete application ────────────────────────────────────────────
    @Operation(summary = "Delete an application (Admin only)")
    @DeleteMapping("/{applicationId}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteApplication(
            @PathVariable Long applicationId) {

        applicationService.deleteApplication(applicationId);
        return ResponseEntity.ok(
                ApiResponse.success("Application deleted successfully", null));
    }

    // ─── Admin: Download resume ───────────────────────────────────────────────
    @Operation(summary = "Download resume of an applicant (Admin only)")
    @GetMapping("/{applicationId}/resume")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<byte[]> downloadResume(
            @PathVariable Long applicationId) {

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Application not found with id: " + applicationId));

        if (application.getResumePath() == null) {
            throw new InvalidFileException("No resume found for this application");
        }

        byte[] fileBytes = fileStorageService.downloadResume(application.getResumePath());

        String resumeUrl  = application.getResumePath();
        String extension  = resumeUrl.substring(resumeUrl.lastIndexOf("."));
        String contentType = extension.equals(".pdf")
                ? "application/pdf" : "application/octet-stream";

        String filename = "resume_application_" + applicationId + extension;

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\"")
                .body(fileBytes);
    }
}