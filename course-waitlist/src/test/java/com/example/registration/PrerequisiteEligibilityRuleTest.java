package com.example.registration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.registration.domain.CourseOffering;
import com.example.registration.domain.Learner;
import com.example.registration.service.PrerequisiteEligibilityRule;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PrerequisiteEligibilityRuleTest {

    private final PrerequisiteEligibilityRule rule = new PrerequisiteEligibilityRule();

    @Test
    @DisplayName("eligible when the prerequisite is completed")
    void eligibleWithPrerequisite() {
        CourseOffering offering = new CourseOffering("CS201", 5, "CS101");

        assertTrue(rule.isEligible(new Learner("a", Set.of("CS101")), offering));
    }

    @Test
    @DisplayName("not eligible when the prerequisite is missing")
    void notEligibleWithoutPrerequisite() {
        CourseOffering offering = new CourseOffering("CS201", 5, "CS101");

        assertFalse(rule.isEligible(new Learner("a", Set.of("MA101")), offering));
    }

    @Test
    @DisplayName("everyone is eligible when the offering has no prerequisite")
    void eligibleWhenNoPrerequisite() {
        CourseOffering offering = new CourseOffering("CS101", 5, null);

        assertTrue(rule.isEligible(new Learner("a", Set.of()), offering));
    }
}
