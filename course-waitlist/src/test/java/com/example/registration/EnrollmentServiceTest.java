package com.example.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.registration.service.DropResult;
import com.example.registration.service.DropStatus;
import com.example.registration.service.EnrollmentResult;
import com.example.registration.service.EnrollmentStatus;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EnrollmentServiceTest {

    private ServiceFixture fixture;

    @BeforeEach
    void setUp() {
        fixture = new ServiceFixture(2);
    }

    // ---- Acceptance criterion 1: capacity available ----

    @Test
    @DisplayName("enrolls an eligible learner while seats remain")
    void enrollsWhenCapacityRemains() {
        EnrollmentResult result = fixture.service.enroll("alice");

        assertEquals(EnrollmentStatus.ENROLLED, result.status());
        assertEquals(List.of("alice"), fixture.service.snapshot().enrolled());
        assertEquals(1, fixture.service.snapshot().seatsAvailable());
    }

    // ---- Acceptance criterion 2: full capacity + duplicates ----

    @Test
    @DisplayName("waitlists eligible learners in arrival order when the course is full")
    void waitlistsWhenFull() {
        fixture.service.enroll("alice");
        fixture.service.enroll("bob");

        EnrollmentResult first = fixture.service.enroll("carol");
        EnrollmentResult second = fixture.service.enroll("dave");

        assertEquals(EnrollmentStatus.WAITLISTED, first.status());
        assertEquals(1, first.waitlistPosition());
        assertEquals(2, second.waitlistPosition());
        assertEquals(List.of("carol", "dave"), fixture.service.snapshot().waitlist());
    }

    @Test
    @DisplayName("duplicate enroll request does not create a second enrollment")
    void duplicateEnrollIsIdempotent() {
        fixture.service.enroll("alice");

        EnrollmentResult duplicate = fixture.service.enroll("alice");

        assertEquals(EnrollmentStatus.ALREADY_ENROLLED, duplicate.status());
        assertEquals(List.of("alice"), fixture.service.snapshot().enrolled());
    }

    @Test
    @DisplayName("duplicate waitlist request keeps the original position")
    void duplicateWaitlistRequestKeepsPosition() {
        fillCourse();
        fixture.service.enroll("carol");
        fixture.service.enroll("dave");

        EnrollmentResult duplicate = fixture.service.enroll("carol");

        assertEquals(EnrollmentStatus.ALREADY_WAITLISTED, duplicate.status());
        assertEquals(1, duplicate.waitlistPosition());
        assertEquals(List.of("carol", "dave"), fixture.service.snapshot().waitlist());
    }

    // ---- Acceptance criterion 3: drop + FIFO promotion ----

    @Test
    @DisplayName("drop frees a seat and promotes the earliest waitlisted learner")
    void dropPromotesFifo() {
        fillCourse();
        fixture.service.enroll("carol");
        fixture.service.enroll("dave");

        DropResult result = fixture.service.drop("alice");

        assertEquals(DropStatus.DROPPED, result.status());
        assertEquals("carol", result.promoted().orElseThrow());
        assertEquals(List.of("bob", "carol"), fixture.service.snapshot().enrolled());
        assertEquals(List.of("dave"), fixture.service.snapshot().waitlist());
    }

    @Test
    @DisplayName("drop with an empty waitlist simply opens a seat")
    void dropWithEmptyWaitlistOpensSeat() {
        fillCourse();

        DropResult result = fixture.service.drop("alice");

        assertTrue(result.promoted().isEmpty());
        assertEquals(1, fixture.service.snapshot().seatsAvailable());
    }

    // ---- Acceptance criterion 4: ineligible learners ----

    @Test
    @DisplayName("learner without the prerequisite is not enrolled even when seats are open")
    void prerequisiteFailureWithOpenSeat() {
        EnrollmentResult result = fixture.service.enroll("erin");

        assertEquals(EnrollmentStatus.NOT_ELIGIBLE, result.status());
        assertTrue(fixture.service.snapshot().enrolled().isEmpty());
    }

    @Test
    @DisplayName("learner without the prerequisite is not waitlisted when the course is full")
    void prerequisiteFailureWhenFull() {
        fillCourse();

        EnrollmentResult result = fixture.service.enroll("erin");

        assertEquals(EnrollmentStatus.NOT_ELIGIBLE, result.status());
        assertTrue(fixture.service.snapshot().waitlist().isEmpty());
    }

    @Test
    @DisplayName("ineligible learner at the front is skipped but keeps their place")
    void ineligibleFrontLearnerIsSkippedAndRetained() {
        fillCourse();
        fixture.service.enroll("carol");
        fixture.service.enroll("dave");
        fixture.learners.save(ServiceFixture.ineligibleLearner("carol")); // eligibility lost while waiting

        DropResult result = fixture.service.drop("alice");

        assertEquals("dave", result.promoted().orElseThrow());
        assertEquals(List.of("bob", "dave"), fixture.service.snapshot().enrolled());
        assertEquals(List.of("carol"), fixture.service.snapshot().waitlist());
    }

    @Test
    @DisplayName("a retained learner is promoted on a later drop once eligible again")
    void retainedLearnerPromotedWhenEligibleAgain() {
        fillCourse();
        fixture.service.enroll("carol");
        fixture.learners.save(ServiceFixture.ineligibleLearner("carol"));
        fixture.service.drop("alice"); // nobody eligible: seat stays open
        fixture.learners.save(ServiceFixture.eligibleLearner("carol"));

        DropResult result = fixture.service.drop("bob");

        assertEquals("carol", result.promoted().orElseThrow());
        assertTrue(fixture.service.snapshot().waitlist().isEmpty());
    }

    @Test
    @DisplayName("no eligible waitlisted learner leaves the seat open and the waitlist intact")
    void noEligibleLearnerLeavesSeatOpen() {
        fillCourse();
        fixture.service.enroll("carol");
        fixture.learners.save(ServiceFixture.ineligibleLearner("carol"));

        DropResult result = fixture.service.drop("alice");

        assertEquals(DropStatus.DROPPED, result.status());
        assertTrue(result.promoted().isEmpty());
        assertEquals(List.of("carol"), fixture.service.snapshot().waitlist());
        assertEquals(1, fixture.service.snapshot().seatsAvailable());
    }

    // ---- Acceptance criterion 5: invalid and repeated requests ----

    @Test
    @DisplayName("repeated drop returns NOT_ENROLLED and does not promote twice")
    void repeatedDropDoesNotCorruptState() {
        fillCourse();
        fixture.service.enroll("carol");
        fixture.service.enroll("dave");
        fixture.service.drop("alice");

        DropResult repeated = fixture.service.drop("alice");

        assertEquals(DropStatus.NOT_ENROLLED, repeated.status());
        assertEquals(List.of("bob", "carol"), fixture.service.snapshot().enrolled());
        assertEquals(List.of("dave"), fixture.service.snapshot().waitlist());
    }

    @Test
    @DisplayName("dropping a learner who is only waitlisted does not touch the roster")
    void dropOfWaitlistedOnlyLearnerIsRejected() {
        fillCourse();
        fixture.service.enroll("carol");

        DropResult result = fixture.service.drop("carol");

        assertEquals(DropStatus.NOT_ENROLLED, result.status());
        assertEquals(List.of("carol"), fixture.service.snapshot().waitlist());
    }

    @Test
    @DisplayName("invalid enroll requests are rejected without changing state")
    void invalidEnrollRequests() {
        assertEquals(EnrollmentStatus.INVALID_REQUEST, fixture.service.enroll(null).status());
        assertEquals(EnrollmentStatus.INVALID_REQUEST, fixture.service.enroll("   ").status());
        assertEquals(EnrollmentStatus.INVALID_REQUEST, fixture.service.enroll("ghost").status());
        assertTrue(fixture.service.snapshot().enrolled().isEmpty());
    }

    @Test
    @DisplayName("invalid drop requests are rejected without changing state")
    void invalidDropRequests() {
        fixture.service.enroll("alice");

        assertEquals(DropStatus.INVALID_REQUEST, fixture.service.drop(null).status());
        assertEquals(DropStatus.INVALID_REQUEST, fixture.service.drop(" ").status());
        assertEquals(DropStatus.NOT_ENROLLED, fixture.service.drop("ghost").status());
        assertEquals(List.of("alice"), fixture.service.snapshot().enrolled());
    }

    @Test
    @DisplayName("surrounding whitespace in the learner id is ignored")
    void learnerIdIsTrimmed() {
        fixture.service.enroll(" alice ");

        assertEquals(EnrollmentStatus.ALREADY_ENROLLED, fixture.service.enroll("alice").status());
    }

    // ---- Fairness: open seats go to waiting learners before new requests ----

    @Test
    @DisplayName("a new learner cannot take an open seat ahead of a waitlisted learner who regained eligibility")
    void newLearnerCannotJumpTheQueue() {
        fillCourse();
        fixture.service.enroll("carol");
        fixture.learners.save(ServiceFixture.ineligibleLearner("carol"));
        fixture.service.drop("alice");                       // seat opens, carol skipped and retained
        fixture.learners.save(ServiceFixture.eligibleLearner("carol")); // carol qualifies again

        EnrollmentResult dave = fixture.service.enroll("dave");

        assertEquals(EnrollmentStatus.WAITLISTED, dave.status());
        assertEquals(List.of("bob", "carol"), fixture.service.snapshot().enrolled());
        assertEquals(List.of("dave"), fixture.service.snapshot().waitlist());
    }

    @Test
    @DisplayName("a new eligible learner takes an open seat when nobody waiting is eligible")
    void newLearnerTakesSeatWhenNoOneWaitingIsEligible() {
        fillCourse();
        fixture.service.enroll("carol");
        fixture.learners.save(ServiceFixture.ineligibleLearner("carol"));
        fixture.service.drop("alice");

        EnrollmentResult dave = fixture.service.enroll("dave");

        assertEquals(EnrollmentStatus.ENROLLED, dave.status());
        assertEquals(List.of("carol"), fixture.service.snapshot().waitlist());
    }

    @Test
    @DisplayName("processWaitlist fills open seats once waiting learners become eligible")
    void processWaitlistPromotesAfterEligibilityChange() {
        fillCourse();
        fixture.service.enroll("carol");
        fixture.learners.save(ServiceFixture.ineligibleLearner("carol"));
        fixture.service.drop("alice");
        fixture.learners.save(ServiceFixture.eligibleLearner("carol"));

        List<String> promoted = fixture.service.processWaitlist();

        assertEquals(List.of("carol"), promoted);
        assertEquals(List.of("bob", "carol"), fixture.service.snapshot().enrolled());
        assertTrue(fixture.service.processWaitlist().isEmpty()); // idempotent
    }

    @Test
    @DisplayName("a repeated enroll after promotion reports ALREADY_ENROLLED")
    void promotedLearnerCannotEnrollAgain() {
        fillCourse();
        fixture.service.enroll("carol");
        fixture.service.drop("alice");

        assertEquals(EnrollmentStatus.ALREADY_ENROLLED, fixture.service.enroll("carol").status());
        assertEquals(List.of("bob", "carol"), fixture.service.snapshot().enrolled());
    }

    @Test
    @DisplayName("learner ids are case-sensitive")
    void learnerIdsAreCaseSensitive() {
        assertEquals(EnrollmentStatus.INVALID_REQUEST, fixture.service.enroll("ALICE").status());
    }

    private void fillCourse() {
        fixture.service.enroll("alice");
        fixture.service.enroll("bob");
    }
}
