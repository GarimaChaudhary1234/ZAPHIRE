package com.ZapHire.ZapHire_backend.controller;

import com.ZapHire.ZapHire_backend.dto.ApiResponse;
import com.ZapHire.ZapHire_backend.dto.JobPostingRequest;
import com.ZapHire.ZapHire_backend.dto.JobPostingResponse;
import com.ZapHire.ZapHire_backend.dto.PageResponse;
import com.ZapHire.ZapHire_backend.service.JobPostingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/jobs")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Jobs", description = "Job Posting APIs")
public class JobController {

    private final JobPostingService jobPostingService;

    @Operation(summary = "Create a new job posting (Admin only)")
    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<ApiResponse<JobPostingResponse>> createJob(
            @Valid @RequestBody JobPostingRequest request,
            Authentication authentication) {

        JobPostingResponse response = jobPostingService.createJob(
                request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Job posted successfully", response));
    }

    @Operation(summary = "Update a job posting (Admin only)")
    @PutMapping("/{jobId}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<ApiResponse<JobPostingResponse>> updateJob(
            @PathVariable Long jobId,
            @Valid @RequestBody JobPostingRequest request) {

        return ResponseEntity.ok(ApiResponse.success("Job updated successfully",
                jobPostingService.updateJob(jobId, request)));
    }

    @Operation(summary = "Close a job posting (Admin only)")
    @PatchMapping("/{jobId}/close")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<ApiResponse<JobPostingResponse>> closeJob(
            @PathVariable Long jobId) {

        return ResponseEntity.ok(ApiResponse.success("Job closed successfully",
                jobPostingService.closeJob(jobId)));
    }

    @Operation(summary = "Get all open jobs with pagination and search")
    @GetMapping("/open")
    public ResponseEntity<ApiResponse<PageResponse<JobPostingResponse>>> getOpenJobs(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false)    String keyword) {

        return ResponseEntity.ok(ApiResponse.success("Open jobs fetched",
                jobPostingService.getAllOpenJobs(page, size, keyword)));
    }

    @Operation(summary = "Get all jobs with pagination (Admin only)")
    @GetMapping("/all")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<JobPostingResponse>>> getAllJobs(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(ApiResponse.success("All jobs fetched",
                jobPostingService.getAllJobs(page, size)));
    }

    @Operation(summary = "Get job by ID")
    @GetMapping("/{jobId}")
    public ResponseEntity<ApiResponse<JobPostingResponse>> getJobById(
            @PathVariable Long jobId) {
        return ResponseEntity.ok(ApiResponse.success("Job fetched",
                jobPostingService.getJobById(jobId)));
    }

    @Operation(summary = "Delete a job posting (Admin only — only if no applications)")
    @DeleteMapping("/{jobId}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteJob(
            @PathVariable Long jobId) {

        jobPostingService.deleteJob(jobId);
        return ResponseEntity.ok(
                ApiResponse.success("Job deleted successfully", null));
    }
}