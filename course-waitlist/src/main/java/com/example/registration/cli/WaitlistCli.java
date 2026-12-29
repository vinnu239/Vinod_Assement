package com.example.registration.cli;

import com.example.registration.domain.CourseOffering;
import com.example.registration.domain.Learner;
import com.example.registration.service.EnrollmentService;
import com.example.registration.repository.InMemoryLearnerRepository;
import com.example.registration.service.PrerequisiteEligibilityRule;
import java.util.Scanner;
import java.util.Set;

/**
 * Tiny command-line prototype: commands are {@code enroll <id>}, {@code drop <id>},
 * {@code status} and {@code quit}. Demo learners: alice, bob, carol (completed CS101), erin (none).
 */
public final class WaitlistCli {

    private static final String PREREQUISITE = "CS101";

    private WaitlistCli() {
    }

    public static void main(String[] args) {
        InMemoryLearnerRepository learners = new InMemoryLearnerRepository();
        for (String id : new String[] {"alice", "bob", "carol"}) {
            learners.save(new Learner(id, Set.of(PREREQUISITE)));
        }
        learners.save(new Learner("erin", Set.of()));

        EnrollmentService service = new EnrollmentService(
                new CourseOffering("CS201", 2, PREREQUISITE), learners, new PrerequisiteEligibilityRule());

        System.out.println("CS201 (capacity 2, prerequisite CS101). Commands: enroll <id> | drop <id> | status | quit");
        try (Scanner scanner = new Scanner(System.in)) {
            while (scanner.hasNextLine()) {
                String[] parts = scanner.nextLine().trim().split("\\s+", 2);
                String argument = parts.length > 1 ? parts[1] : null;
                switch (parts[0].toLowerCase()) {
                    case "enroll" -> System.out.println(service.enroll(argument));
                    case "drop" -> System.out.println(service.drop(argument));
                    case "status" -> System.out.println(service.snapshot());
                    case "quit" -> {
                        return;
                    }
                    default -> System.out.println("Unknown command");
                }
            }
        }
    }
}
