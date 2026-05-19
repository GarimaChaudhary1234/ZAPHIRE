package com.ZapHire.ZapHire_backend.service;

import com.ZapHire.ZapHire_backend.dto.*;
import com.ZapHire.ZapHire_backend.entity.Application;
import com.ZapHire.ZapHire_backend.entity.User;
import com.ZapHire.ZapHire_backend.enums.Role;
import com.ZapHire.ZapHire_backend.exception.InvalidCredentialsException;
import com.ZapHire.ZapHire_backend.exception.ResourceNotFoundException;
import com.ZapHire.ZapHire_backend.exception.UnauthorizedActionException;
import com.ZapHire.ZapHire_backend.repository.ApplicationRepository;
import com.ZapHire.ZapHire_backend.repository.UserRepository;
import com.ZapHire.ZapHire_backend.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final ApplicationRepository applicationRepository;
    private final AuditLogService auditLogService;

    @Value("${zaphire.admin.secret-key}")
    private String adminSecretKey;

    // ✅ Job Seeker registration — always ROLE_JOB_SEEKER
    public AuthResponse register(RegisterRequest request) {

        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email already registered");  // → 400
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.ROLE_JOB_SEEKER)
                .build();

        userRepository.save(user);
        auditLogService.logRegistration(user.getEmail(), user.getRole().name());

        String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name());

        return AuthResponse.builder()
                .token(token)
                .email(user.getEmail())
                .name(user.getName())
                .role(user.getRole().name())
                .message("Job Seeker registered successfully")
                .build();
    }

    // ✅ Admin registration — protected by secret key
    public AuthResponse registerAdmin(AdminRegisterRequest request) {

        if (!request.getAdminSecretKey().equals(adminSecretKey)) {
            throw new InvalidCredentialsException("Invalid admin secret key"); // → 401
        }
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email already registered");    // → 400
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.ROLE_ADMIN)
                .build();

        userRepository.save(user);
        auditLogService.logRegistration(user.getEmail(), user.getRole().name());

        String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name());

        return AuthResponse.builder()
                .token(token)
                .email(user.getEmail())
                .name(user.getName())
                .role(user.getRole().name())
                .message("Admin registered successfully")
                .build();
    }

    // ✅ Login — works for both roles
    public AuthResponse login(LoginRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("No account found with this email"));  // → 404

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("Incorrect password");  // → 401
        }

        String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name());

        auditLogService.logLogin(user.getEmail(), user.getRole().name());
        return AuthResponse.builder()
                .token(token)
                .email(user.getEmail())
                .name(user.getName())
                .role(user.getRole().name())
                .message("Login successful")
                .build();
    }

    // ✅ Admin deletes a user account
    public void deleteUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + userId));

        // Prevent deleting admin accounts
        if (user.getRole() == Role.ROLE_ADMIN) {
            throw new UnauthorizedActionException(
                    "Admin accounts cannot be deleted");
        }

        // ✅ Delete user's applications first (foreign key constraint)
        List<Application> userApplications = applicationRepository
                .findByApplicantId(userId);

        if (!userApplications.isEmpty()) {
            applicationRepository.deleteAll(userApplications);
            log.info("Deleted {} applications for user: {}",
                    userApplications.size(), userId);
        }

        // Now safe to delete user
        userRepository.deleteById(userId);
        auditLogService.logUserDeleted(userId, "admin");
        log.info("User deleted by admin: {}", userId);
    }
    public List<AuthResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(user -> AuthResponse.builder()
                        .email(user.getEmail())
                        .name(user.getName())
                        .role(user.getRole().name())
                        .build())
                .toList();
    }
}