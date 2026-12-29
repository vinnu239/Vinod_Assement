package com.example.registration.service;

import com.example.registration.domain.CourseOffering;
import com.example.registration.domain.Learner;

/**
 * A learner is eligible when the offering has no prerequisite, or the learner has completed it.
 */
public class PrerequisiteEligibilityRule implements EligibilityRule {

    @Override
    public boolean isEligible(Learner learner, CourseOffering offering) {
        return offering.prerequisite().map(learner::hasCompleted).orElse(true);
    }
}
