package com.example.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.registration.domain.Roster;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RosterTest {

    @Test
    @DisplayName("refuses to exceed capacity")
    void refusesToExceedCapacity() {
        Roster roster = new Roster(1);
        roster.enroll("alice");

        assertThrows(IllegalStateException.class, () -> roster.enroll("bob"));
    }

    @Test
    @DisplayName("refuses a learner who is already enrolled or waitlisted")
    void refusesDuplicates() {
        Roster roster = new Roster(1);
        roster.enroll("alice");
        roster.addToWaitlist("bob");

        assertThrows(IllegalStateException.class, () -> roster.addToWaitlist("alice"));
        assertThrows(IllegalStateException.class, () -> roster.addToWaitlist("bob"));
        assertThrows(IllegalStateException.class, () -> roster.enroll("bob"));
    }

    @Test
    @DisplayName("promote requires a waitlisted learner and an open seat")
    void promoteGuards() {
        Roster roster = new Roster(1);
        roster.enroll("alice");
        roster.addToWaitlist("bob");

        assertThrows(IllegalStateException.class, () -> roster.promote("bob")); // full
        roster.removeEnrolled("alice");
        assertThrows(IllegalStateException.class, () -> roster.promote("zoe")); // not waitlisted
        roster.promote("bob");

        assertEquals(List.of("bob"), roster.enrolledInOrder());
    }
}
