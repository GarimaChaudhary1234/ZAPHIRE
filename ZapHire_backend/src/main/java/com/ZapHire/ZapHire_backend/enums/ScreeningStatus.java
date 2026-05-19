package com.ZapHire.ZapHire_backend.enums;

public enum ScreeningStatus {
    PENDING,      // just applied, not yet screened
    COMPLETED,    // screening done, score available
    FAILED        // could not read resume (corrupted/image PDF)
}