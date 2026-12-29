package com.example.registration.service;

import java.util.Optional;

/**
 * Result of {@link EnrollmentService#drop(String)}.
 *
 * @param promotedLearnerId learner moved from the waitlist into the freed seat, or null if none
 */
public record DropResult(DropStatus status, String learnerId, String promotedLearnerId, String message) {

    public Optional<String> promoted() {
        return Optional.ofNullable(promotedLearnerId);
    }
}
