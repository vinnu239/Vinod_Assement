package com.example.registration;

import com.example.registration.domain.CourseOffering;
import com.example.registration.domain.Learner;
import com.example.registration.service.EnrollmentService;
import com.example.registration.repository.InMemoryLearnerRepository;
import com.example.registration.service.PrerequisiteEligibilityRule;
import java.util.Set;

/**
 * Shared test setup: CS201, capacity 2, prerequisite CS101.
 * alice, bob, carol, dave have completed CS101; erin has not.
 */
final class ServiceFixture {

    static final String PREREQUISITE = "CS101";

    final InMemoryLearnerRepository learners = new InMemoryLearnerRepository();
    final EnrollmentService service;

    ServiceFixture(int capacity) {
        for (String id : new String[] {"alice", "bob", "carol", "dave"}) {
            learners.save(eligibleLearner(id));
        }
        learners.save(new Learner("erin", Set.of()));
        service = new EnrollmentService(
                new CourseOffering("CS201", capacity, PREREQUISITE), learners, new PrerequisiteEligibilityRule());
    }

    static Learner eligibleLearner(String id) {
        return new Learner(id, Set.of(PREREQUISITE));
    }

    static Learner ineligibleLearner(String id) {
        return new Learner(id, Set.of());
    }
}
