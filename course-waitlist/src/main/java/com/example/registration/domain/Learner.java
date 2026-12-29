package com.example.registration.domain;

import java.util.Set;

/**
 * A learner and the course codes they have already completed.
 */
public record Learner(String id, Set<String> completedCourses) {

    public Learner {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        completedCourses = Set.copyOf(completedCourses);
    }

    public boolean hasCompleted(String courseCode) {
        return completedCourses.contains(courseCode);
    }
}
