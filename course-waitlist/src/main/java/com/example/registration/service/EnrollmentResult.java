package com.example.registration.service;

/**
 * Result of {@link EnrollmentService#enroll(String)}.
 *
 * @param waitlistPosition 1-based position when waitlisted, otherwise 0
 */
public record EnrollmentResult(EnrollmentStatus status, String learnerId, int waitlistPosition, String message) {

    static EnrollmentResult of(EnrollmentStatus status, String learnerId, String message) {
        return new EnrollmentResult(status, learnerId, 0, message);
    }

    static EnrollmentResult waitlisted(EnrollmentStatus status, String learnerId, int position, String message) {
        return new EnrollmentResult(status, learnerId, position, message);
    }
}
