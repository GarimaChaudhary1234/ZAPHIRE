package com.ZapHire.ZapHire_backend.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class AuditLogService {

    // ─── Auth Events ──────────────────────────────────────────────────────────
    public void logRegistration(String email, String role) {
        log.info("AUDIT | event=USER_REGISTERED | email={} | role={}", email, role);
    }

    public void logLogin(String email, String role) {
        log.info("AUDIT | event=USER_LOGIN | email={} | role={}", email, role);
    }

    // ─── Job Events ───────────────────────────────────────────────────────────
    public void logJobCreated(Long jobId, String title, String adminEmail) {
        log.info("AUDIT | event=JOB_CREATED | jobId={} | title={} | admin={}",
                jobId, title, adminEmail);
    }

    public void logJobClosed(Long jobId, String title, String adminEmail) {
        log.info("AUDIT | event=JOB_CLOSED | jobId={} | title={} | admin={}",
                jobId, title, adminEmail);
    }

    public void logJobDeleted(Long jobId, String adminEmail) {
        log.info("AUDIT | event=JOB_DELETED | jobId={} | admin={}",
                jobId, adminEmail);
    }

    // ─── Application Events ───────────────────────────────────────────────────
    public void logApplicationSubmitted(Long applicationId, Long jobId,
                                        String applicantEmail) {
        log.info("AUDIT | event=APPLICATION_SUBMITTED | appId={} | jobId={} | applicant={}",
                applicationId, jobId, applicantEmail);
    }

    public void logApplicationStatusChanged(Long applicationId,
                                            String oldStatus,
                                            String newStatus,
                                            String adminEmail) {
        log.info("AUDIT | event=STATUS_CHANGED | appId={} | from={} | to={} | admin={}",
                applicationId, oldStatus, newStatus, adminEmail);
    }

    public void logApplicationWithdrawn(Long applicationId, String applicantEmail) {
        log.info("AUDIT | event=APPLICATION_WITHDRAWN | appId={} | applicant={}",
                applicationId, applicantEmail);
    }

    // ─── Screening Events ─────────────────────────────────────────────────────
    public void logScreeningCompleted(Long applicationId, Double score, String grade) {
        log.info("AUDIT | event=SCREENING_COMPLETED | appId={} | score={} | grade={}",
                applicationId, score, grade);
    }

    // ─── Security Events ──────────────────────────────────────────────────────
    public void logUnauthorizedAccess(String path, String email) {
        log.warn("AUDIT | event=UNAUTHORIZED_ACCESS | path={} | user={}", path, email);
    }

    public void logUserDeleted(Long userId, String adminEmail) {
        log.info("AUDIT | event=USER_DELETED | userId={} | admin={}", userId, adminEmail);
    }
}