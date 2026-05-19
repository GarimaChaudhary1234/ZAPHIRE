package com.ZapHire.ZapHire_backend.entity;

import com.ZapHire.ZapHire_backend.enums.ApplicationStatus;
import com.ZapHire.ZapHire_backend.enums.ScreeningStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "applications",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"job_posting_id", "applicant_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_posting_id", nullable = false)
    private JobPosting jobPosting;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "applicant_id", nullable = false)
    private User applicant;

    // ─── Personal Info ────────────────────────────────
    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String phone;

    private String city;
    private String linkedInUrl;
    private String portfolioUrl;

    // ─── Education ────────────────────────────────────
    private String highestDegree;       // B.Tech, MCA, MBA etc.
    private String collegeName;
    private String graduationYear;

    // ─── Work Experience ──────────────────────────────
    private String currentCompany;
    private String currentRole;
    private String totalExperience;     // "3 years", "Fresher" etc.

    // ─── Skills ───────────────────────────────────────
    @Column(columnDefinition = "TEXT")
    private String skills;              // comma separated: "Java, Spring Boot, MySQL"

    // ─── Availability ─────────────────────────────────
    private String noticePeriod;        // "Immediate", "30 days", "60 days"
    private String expectedSalary;      // "8 LPA", "12-15 LPA"
    private String workMode;            // REMOTE, HYBRID, ONSITE

    // ─── Resume / Cover Letter ────────────────────────
    @Column(columnDefinition = "TEXT")
    private String coverLetter;

    private String resumePath;          // local file path
    private String linkedInProfileUrl;  // alternative to file upload

    // ─── Status ───────────────────────────────────────
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApplicationStatus status = ApplicationStatus.APPLIED;

    private String adminRemarks;

    // ─── Screening Results ────────────────────────────────
    @Column(name = "screening_score")
    private Double screeningScore;          // 0.0 to 100.0

    @Column(name = "score_breakdown", columnDefinition = "TEXT")
    private String scoreBreakdown;          // JSON string

    @Enumerated(EnumType.STRING)
    @Column(name = "screening_status")
    private ScreeningStatus screeningStatus = ScreeningStatus.PENDING;

    @CreationTimestamp
    private LocalDateTime appliedAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}