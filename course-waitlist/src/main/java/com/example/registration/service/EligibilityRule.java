package com.example.registration.service;

import com.example.registration.domain.CourseOffering;
import com.example.registration.domain.Learner;

/**
 * Decides whether a learner may hold a seat in an offering.
 */
public interface EligibilityRule {

    boolean isEligible(Learner learner, CourseOffering offering);
}
