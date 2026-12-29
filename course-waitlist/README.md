# Course Waitlist – Enrollment, Drop & FIFO Promotion

Bounded slice for **one course offering**: enroll, drop, and FIFO waitlist promotion with a prerequisite check.
No starter project was supplied, so this uses the allowed fallback: plain Java 17, in-memory store, tiny CLI.

## Setup & run
Requirements: JDK 17+, Maven 3.8+.

```bash
mvn test                                   # run all automated tests
mvn -q compile exec:java                   # run the CLI (enroll <id> | drop <id> | status | quit)
./scripts/check-secrets.sh                 # secret scan before committing
```

## Assumptions (stated per the assessment)
1. **Prerequisite rule:** a learner is eligible if the offering has no prerequisite, or the learner's completed-courses set contains it.
2. **Eligibility is checked** on enroll/join **and again at promotion time** (records can change while waiting).
3. **Ineligible learners are never enrolled or waitlisted** on request (`NOT_ELIGIBLE`).
4. **Waitlist policy – skip and retain:** if the learner at the front is ineligible at promotion time, they are skipped, **keep their place**, and are re-checked on every later promotion. The earliest *eligible* learner gets the seat. If nobody is eligible the seat stays open.
5. **No queue-jumping:** every `enroll` and `drop` first offers any open seat to the earliest eligible waitlisted learner (`processWaitlist()` can also be called directly). A new request only gets an open seat if nobody waiting is eligible.
6. Learner ids are trimmed and **case-sensitive**; blank/null/unknown ids are `INVALID_REQUEST`.
7. Dropping someone who is not *enrolled* (including waitlist-only or already-dropped) returns `NOT_ENROLLED` and changes nothing.

## Mandatory quality checks – where they are met
| Check | How it is met |
|---|---|
| **SOLID** | **S**: `Roster` (invariants), `EnrollmentService` (workflow), `PrerequisiteEligibilityRule` (policy), `repository` package (data). **O/D**: service depends on `EligibilityRule`, `LearnerRepository` and an injected `Roster` – a new rule needs no service edit. **L**: implementations are drop-in replaceable. **I**: small single-method interfaces. |
| **Duplication** | Single `withLock` helper (no repeated lock/try/finally), shared `normalize`, result factories, `Roster.requireSeat/requireNotKnown`, test `ServiceFixture`, `fillCourse()` and concurrency `runConcurrently` helpers. |
| **Naming convention** | Java standard: `PascalCase` types, `camelCase` methods/fields, intention-revealing test names (`dropPromotesFifo`), packages `domain` / `service` / `cli`. |
| **Secrets** | None in code/config/docs; `.gitignore` blocks `.env`/keys; `scripts/check-secrets.sh` scans before commit; no secrets in AI prompts. |
| **Extra quality** | Immutable records, defensive copies, constructor validation, explicit result enums (no exceptions for expected outcomes), single lock for concurrency, 32 focused tests incl. 4 repeated (50x) concurrency scenarios. |

## Limitations / follow-up risks
- **In-memory only**: state is lost on restart; a real DB would need a transaction/row lock (`SELECT … FOR UPDATE`) instead of the JVM lock, and a single-node assumption.
- Eligibility changes are only noticed on the next `enroll`/`drop`/`processWaitlist()` call (no background job).
- A waitlisted learner cannot voluntarily leave the waitlist (out of scope).
- `Learner` data is a simple completed-course set; no grades, terms, or co-requisites.
- Waitlist scan is O(n) per drop – fine for one offering.

See `docs/DESIGN.md` and `docs/AI-USAGE-RECORD.md`.
