package com.example.registration.domain;

import java.util.List;

/**
 * Immutable point-in-time view of a roster, safe to hand to callers.
 */
public record RosterSnapshot(int capacity, List<String> enrolled, List<String> waitlist) {

    public RosterSnapshot {
        enrolled = List.copyOf(enrolled);
        waitlist = List.copyOf(waitlist);
    }

    public int seatsAvailable() {
        return capacity - enrolled.size();
    }
}
