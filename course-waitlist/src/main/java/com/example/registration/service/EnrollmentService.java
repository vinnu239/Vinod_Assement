package com.example.registration.service;

import com.example.registration.domain.CourseOffering;
import com.example.registration.domain.Learner;
import com.example.registration.domain.Roster;
import com.example.registration.domain.RosterSnapshot;
import com.example.registration.repository.LearnerRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Enrollment, drop and FIFO waitlist promotion for ONE course offering.
 *
 * <p>All state changes happen under a single lock so capacity, enrollment and
 * waitlist stay consistent under concurrent requests.
 *
 * <p>Waitlist policy: an ineligible learner at the front of the queue is
 * <b>skipped but keeps their place</b>; they are re-checked on every later promotion.
 * Open seats are always offered to the earliest eligible waitlisted learner first,
 * so a new request can never jump ahead of someone already waiting.
 */
public class EnrollmentService {

    private final CourseOffering offering;
    private final LearnerRepository learners;
    private final EligibilityRule eligibilityRule;
    private final Roster roster;
    private final ReentrantLock lock = new ReentrantLock();

    public EnrollmentService(CourseOffering offering, LearnerRepository learners,
            EligibilityRule eligibilityRule, Roster roster) {
        this.offering = offering;
        this.learners = learners;
        this.eligibilityRule = eligibilityRule;
        this.roster = roster;
    }

    /** Convenience constructor: an empty roster sized from the offering. */
    public EnrollmentService(CourseOffering offering, LearnerRepository learners, EligibilityRule eligibilityRule) {
        this(offering, learners, eligibilityRule, new Roster(offering.capacity()));
    }

    public EnrollmentResult enroll(String learnerId) {
        String id = normalize(learnerId);
        if (id == null) {
            return EnrollmentResult.of(EnrollmentStatus.INVALID_REQUEST, null, "Learner id is required");
        }
        return withLock(() -> {
            promoteIntoOpenSeats(); // waiting learners get open seats before any new request
            return enrollLocked(id);
        });
    }

    public DropResult drop(String learnerId) {
        String id = normalize(learnerId);
        if (id == null) {
            return new DropResult(DropStatus.INVALID_REQUEST, null, null, "Learner id is required");
        }
        return withLock(() -> {
            if (!roster.removeEnrolled(id)) {
                return new DropResult(DropStatus.NOT_ENROLLED, id, null, "Learner is not enrolled");
            }
            String promotedId = promoteIntoOpenSeats().stream().findFirst().orElse(null);
            return new DropResult(DropStatus.DROPPED, id, promotedId, "Dropped");
        });
    }

    /**
     * Offers any open seats to the earliest eligible waitlisted learners.
     * Useful after eligibility data changes; also invoked automatically by enroll and drop.
     *
     * @return ids promoted by this call, in promotion order
     */
    public List<String> processWaitlist() {
        return withLock(this::promoteIntoOpenSeats);
    }

    public RosterSnapshot snapshot() {
        return withLock(() -> new RosterSnapshot(roster.capacity(), roster.enrolledInOrder(), roster.waitlistInOrder()));
    }

    /** Caller must hold the lock. */
    private EnrollmentResult enrollLocked(String id) {
        if (roster.isEnrolled(id)) {
            return EnrollmentResult.of(EnrollmentStatus.ALREADY_ENROLLED, id, "Already enrolled");
        }
        if (roster.isWaitlisted(id)) {
            return EnrollmentResult.waitlisted(EnrollmentStatus.ALREADY_WAITLISTED, id,
                    roster.waitlistPosition(id), "Already on the waitlist");
        }
        Optional<Learner> learner = learners.findById(id);
        if (learner.isEmpty()) {
            return EnrollmentResult.of(EnrollmentStatus.INVALID_REQUEST, id, "Unknown learner");
        }
        if (!eligibilityRule.isEligible(learner.get(), offering)) {
            return EnrollmentResult.of(EnrollmentStatus.NOT_ELIGIBLE, id, "Prerequisite not met");
        }
        if (roster.hasSeat()) {
            roster.enroll(id);
            return EnrollmentResult.of(EnrollmentStatus.ENROLLED, id, "Enrolled");
        }
        roster.addToWaitlist(id);
        return EnrollmentResult.waitlisted(EnrollmentStatus.WAITLISTED, id,
                roster.waitlistPosition(id), "Course full; added to waitlist");
    }

    /** Caller must hold the lock. Fills every open seat it can, earliest eligible learner first. */
    private List<String> promoteIntoOpenSeats() {
        List<String> promoted = new ArrayList<>();
        while (roster.hasSeat()) {
            Optional<String> next = findEarliestEligibleWaitingLearner();
            if (next.isEmpty()) {
                break;
            }
            roster.promote(next.get());
            promoted.add(next.get());
        }
        return promoted;
    }

    private Optional<String> findEarliestEligibleWaitingLearner() {
        return roster.waitlistInOrder().stream()
                .filter(this::isEligible)
                .findFirst();
    }

    private boolean isEligible(String learnerId) {
        return learners.findById(learnerId)
                .map(learner -> eligibilityRule.isEligible(learner, offering))
                .orElse(false);
    }

    private <T> T withLock(Supplier<T> action) {
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }

    private static String normalize(String learnerId) {
        if (learnerId == null || learnerId.isBlank()) {
            return null;
        }
        return learnerId.trim();
    }
}
