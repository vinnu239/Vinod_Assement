package com.example.registration.service;

/**
 * Outcome of an enrollment request.
 */
public enum EnrollmentStatus {
    ENROLLED,
    WAITLISTED,
    ALREADY_ENROLLED,
    ALREADY_WAITLISTED,
    NOT_ELIGIBLE,
    INVALID_REQUEST
}
