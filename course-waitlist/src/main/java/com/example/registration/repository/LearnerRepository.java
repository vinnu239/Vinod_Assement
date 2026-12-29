package com.example.registration.repository;

import com.example.registration.domain.Learner;
import java.util.Optional;

/**
 * Read access to learner records (including completed courses).
 */
public interface LearnerRepository {

    Optional<Learner> findById(String learnerId);
}
