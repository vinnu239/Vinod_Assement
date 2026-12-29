package com.example.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.registration.repository.InMemoryLearnerRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InMemoryLearnerRepositoryTest {

    @Test
    @DisplayName("returns a saved learner and empty for an unknown id")
    void savesAndFindsLearners() {
        InMemoryLearnerRepository repository = new InMemoryLearnerRepository();
        repository.save(ServiceFixture.eligibleLearner("alice"));

        assertEquals("alice", repository.findById("alice").orElseThrow().id());
        assertTrue(repository.findById("ghost").isEmpty());
    }
}
