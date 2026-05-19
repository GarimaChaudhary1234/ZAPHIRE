package com.ZapHire.ZapHire_backend.controller;

import com.ZapHire.ZapHire_backend.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "User", description = "User profile APIs")
public class UserController {

    @Operation(summary = "Get current logged in user info")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<String>> getMe(Authentication authentication) {
        String email = authentication.getName();
        String role  = authentication.getAuthorities().iterator().next().getAuthority();
        return ResponseEntity.ok(
                ApiResponse.success("Authenticated user",
                        "Email: " + email + " | Role: " + role)
        );
    }

    @Operation(summary = "Admin only dashboard")
    @GetMapping("/admin/dashboard")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<ApiResponse<String>> adminDashboard() {
        return ResponseEntity.ok(
                ApiResponse.success("Welcome Admin", "You have full access")
        );
    }

    @Operation(summary = "Job Seeker only area")
    @GetMapping("/seeker/home")
    @PreAuthorize("hasAuthority('ROLE_JOB_SEEKER')")
    public ResponseEntity<ApiResponse<String>> seekerHome() {
        return ResponseEntity.ok(
                ApiResponse.success("Welcome Job Seeker", "Browse and apply for jobs")
        );
    }
}