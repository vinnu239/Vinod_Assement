package com.example.registration.repository;

import com.example.registration.domain.Learner;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory learner store used by the prototype and the tests.
 */
public class InMemoryLearnerRepository implements LearnerRepository {

    private final Map<String, Learner> learnersById = new ConcurrentHashMap<>();

    public void save(Learner learner) {
        learnersById.put(learner.id(), learner);
    }

    @Override
    public Optional<Learner> findById(String learnerId) {
        return Optional.ofNullable(learnersById.get(learnerId));
    }
}
