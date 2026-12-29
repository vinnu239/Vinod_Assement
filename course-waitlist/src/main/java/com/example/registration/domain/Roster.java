package com.example.registration.domain;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Enrolled learners and the FIFO waitlist of one offering.
 *
 * <p>Invariants enforced here:
 * <ul>
 *   <li>enrolled count never exceeds capacity;</li>
 *   <li>a learner is never both enrolled and waitlisted;</li>
 *   <li>a learner appears at most once in either collection.</li>
 * </ul>
 * This class is NOT thread-safe; callers (the service) must serialise access.
 */
public class Roster {

    private final int capacity;
    private final Set<String> enrolled = new LinkedHashSet<>();
    private final Set<String> waitlist = new LinkedHashSet<>(); // insertion order == FIFO order

    public Roster(int capacity) {
        this.capacity = capacity;
    }

    public boolean hasSeat() {
        return enrolled.size() < capacity;
    }

    public boolean isEnrolled(String learnerId) {
        return enrolled.contains(learnerId);
    }

    public boolean isWaitlisted(String learnerId) {
        return waitlist.contains(learnerId);
    }

    /** 1-based position in the waitlist, or 0 when the learner is not waitlisted. */
    public int waitlistPosition(String learnerId) {
        int position = 1;
        for (String id : waitlist) {
            if (id.equals(learnerId)) {
                return position;
            }
            position++;
        }
        return 0;
    }

    public void enroll(String learnerId) {
        requireNotKnown(learnerId);
        requireSeat();
        enrolled.add(learnerId);
    }

    public void addToWaitlist(String learnerId) {
        requireNotKnown(learnerId);
        waitlist.add(learnerId);
    }

    /** Removes an enrolled learner; returns false when the learner was not enrolled. */
    public boolean removeEnrolled(String learnerId) {
        return enrolled.remove(learnerId);
    }

    /** Moves a waitlisted learner into an open seat, keeping everyone else's order. */
    public void promote(String learnerId) {
        if (!waitlist.contains(learnerId)) {
            throw new IllegalStateException("Learner is not waitlisted: " + learnerId);
        }
        requireSeat();
        waitlist.remove(learnerId);
        enrolled.add(learnerId);
    }

    public List<String> waitlistInOrder() {
        return new ArrayList<>(waitlist);
    }

    public List<String> enrolledInOrder() {
        return new ArrayList<>(enrolled);
    }

    public int capacity() {
        return capacity;
    }

    private void requireNotKnown(String learnerId) {
        if (enrolled.contains(learnerId) || waitlist.contains(learnerId)) {
            throw new IllegalStateException("Learner already on roster: " + learnerId);
        }
    }

    private void requireSeat() {
        if (!hasSeat()) {
            throw new IllegalStateException("No seat available");
        }
    }
}
