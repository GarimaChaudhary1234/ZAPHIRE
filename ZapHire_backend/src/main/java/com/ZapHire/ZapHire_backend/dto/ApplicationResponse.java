package com.ZapHire.ZapHire_backend.dto;

import com.ZapHire.ZapHire_backend.enums.ApplicationStatus;
import com.ZapHire.ZapHire_backend.enums.ScreeningStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ApplicationResponse {

    private Long id;
    private Long jobId;
    private String jobTitle;
    private String jobLocation;
    private String jobDepartment;

    // Personal Info
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String city;
    private String linkedInUrl;
    private String portfolioUrl;

    // Education
    private String highestDegree;
    private String collegeName;
    private String graduationYear;

    // Work Experience
    private String currentCompany;
    private String currentRole;
    private String totalExperience;

    // Skills
    private String skills;

    // Availability
    private String noticePeriod;
    private String expectedSalary;
    private String workMode;

    // Resume
    private String coverLetter;
    private String resumePath;
    private String linkedInProfileUrl;

    // Status
    private ApplicationStatus status;
    private String adminRemarks;
    private LocalDateTime appliedAt;

    // ─── Screening Results ────────────────────────────────
    private Double screeningScore;
    private String grade;
    private String recommendation;
    private List<String> matchedSkills;
    private List<String> missingSkills;
    private ScreeningStatus screeningStatus;
}