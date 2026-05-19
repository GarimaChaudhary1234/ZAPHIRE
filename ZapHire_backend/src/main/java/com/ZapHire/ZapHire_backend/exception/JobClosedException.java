package com.ZapHire.ZapHire_backend.exception;

public class JobClosedException extends RuntimeException {
    public JobClosedException(String message) {
        super(message);
    }
}