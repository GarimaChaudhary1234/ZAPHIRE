package com.ZapHire.ZapHire_backend.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ApplyRequest {

    // ─── Personal Info ────────────────────────────────
    @NotBlank(message = "First name is required")
    private String firstName;

    @NotBlank(message = "Last name is required")
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email")
    private String email;

    @NotBlank(message = "Phone number is required")
    @Pattern(
            regexp = "^[+]?[0-9]{10,13}$",
            message = "Enter a valid phone number"
    )
    private String phone;

    private String city;
    private String linkedInUrl;
    private String portfolioUrl;

    // ─── Education ────────────────────────────────────
    @NotBlank(message = "Highest degree is required")
    private String highestDegree;

    @NotBlank(message = "College name is required")
    private String collegeName;

    @NotBlank(message = "Graduation year is required")
    private String graduationYear;

    // ─── Work Experience ──────────────────────────────
    private String currentCompany;      // optional for freshers
    private String currentRole;         // optional for freshers

    @NotBlank(message = "Total experience is required (put 'Fresher' if applicable)")
    private String totalExperience;

    // ─── Skills ───────────────────────────────────────
    @NotBlank(message = "Please list your skills")
    private String skills;

    // ─── Availability ─────────────────────────────────
    @NotBlank(message = "Notice period is required")
    private String noticePeriod;

    @NotBlank(message = "Expected salary is required")
    private String expectedSalary;

    @NotBlank(message = "Work mode preference is required")
    private String workMode;

    // ─── Cover Letter ─────────────────────────────────
    private String coverLetter;         // optional

    // ─── Resume — one of these two is required ────────
    // resumeFile comes as MultipartFile (handled in controller)
    private String linkedInProfileUrl;  // alternative if no file
}