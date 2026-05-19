package com.ZapHire.ZapHire_backend.dto;

import com.ZapHire.ZapHire_backend.enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateApplicationStatusRequest {

    @NotNull(message = "Status is required")
    private ApplicationStatus status;

    private String adminRemarks;
}