package com.ZapHire.ZapHire_backend.dto;

import com.ZapHire.ZapHire_backend.enums.JobStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class JobPostingResponse {
    private Long id;
    private String title;
    private String description;
    private String department;
    private String location;
    private String experienceRequired;
    private String skillsRequired;
    private String jobType;
    private JobStatus status;
    private String postedBy;
    private LocalDateTime createdAt;
}