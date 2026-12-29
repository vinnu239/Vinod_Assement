package com.example.registration.domain;

import java.util.Optional;

/**
 * A single course offering: its code, seat capacity and optional prerequisite.
 */
public record CourseOffering(String courseCode, int capacity, String prerequisiteCourseCode) {

    public CourseOffering {
        if (courseCode == null || courseCode.isBlank()) {
            throw new IllegalArgumentException("courseCode must not be blank");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be greater than zero");
        }
        if (prerequisiteCourseCode != null && prerequisiteCourseCode.isBlank()) {
            throw new IllegalArgumentException("prerequisiteCourseCode must be null or non-blank");
        }
    }

    public Optional<String> prerequisite() {
        return Optional.ofNullable(prerequisiteCourseCode);
    }
}
