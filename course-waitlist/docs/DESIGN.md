# Design Specification – Course Waitlist

## 1. Service boundary
One `EnrollmentService` per `CourseOffering`. Public API: `enroll(learnerId)`, `drop(learnerId)`, `snapshot()`.
Out of scope: frontend, catalog, payments, identity, multi-term, deployment, new database.

```
CLI / caller ──> EnrollmentService ──> Roster (enrolled set + FIFO waitlist, injected)
                      │  ├─> LearnerRepository (repository package; in-memory impl)
                      │  └─> EligibilityRule  (interface; PrerequisiteEligibilityRule)
```

## 2. Data model
| Type | Fields |
|---|---|
| `CourseOffering` | `courseCode`, `capacity > 0`, optional `prerequisiteCourseCode` |
| `Learner` | `id`, immutable `completedCourses` |
| `Roster` | `LinkedHashSet enrolled`, `LinkedHashSet waitlist` (insertion order = FIFO), `capacity` |
| `EnrollmentResult` | `status`, `learnerId`, `waitlistPosition`, `message` |
| `DropResult` | `status`, `learnerId`, `promotedLearnerId`, `message` |

Statuses – enroll: `ENROLLED, WAITLISTED, ALREADY_ENROLLED, ALREADY_WAITLISTED, NOT_ELIGIBLE, INVALID_REQUEST`; drop: `DROPPED, NOT_ENROLLED, INVALID_REQUEST`.

## 3. Invariants (enforced in `Roster`, asserted in tests)
1. `enrolled.size() <= capacity`
2. A learner is in at most one of {enrolled, waitlist}, at most once.
3. Waitlist order is arrival order; promotion never reorders remaining learners.
4. Only eligible learners are ever enrolled (checked at join and at promotion).
5. Invalid, duplicate, or repeated requests leave state unchanged.
6. An open seat is never given to a new request while an eligible learner is waiting.

## 4. Enrollment flow
validate id → **offer open seats to waiting learners first** → already enrolled? → already waitlisted? → learner known? → eligible? → seat free ? **enroll** : **waitlist**.

## 5. Waitlist promotion rule
On a successful drop: iterate waitlist in FIFO order, promote the **first learner who is eligible now**. Ineligible learners are **skipped and retained** in place. No eligible learner → seat remains open. The same promotion step runs at the start of every `enroll`, so a new request can never take a seat ahead of an eligible waiting learner (fairness invariant 6).

## 6. Concurrency approach
All mutating operations and `snapshot()` run under one `ReentrantLock` via a single `withLock` helper, making check-then-act sequences (seat check + add, remove + promote) atomic. `Roster` is deliberately not thread-safe; the lock is the single synchronisation point. Verified by four scenarios (parallel enrolls, duplicate requests from one learner, parallel drops with FIFO check, mixed enroll/drop), each repeated 50 times with 60 threads released simultaneously.

## 7. Trade-offs
- Lock vs. concurrent collections: a lock is simpler and correct for compound operations.
- Result objects instead of exceptions for expected outcomes (duplicates, ineligible) → clear, testable responses.
- Interfaces only where a real variation point exists (eligibility, learner lookup); no policy engine.
