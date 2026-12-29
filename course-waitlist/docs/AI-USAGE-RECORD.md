# AI Prompt & Use Record

**AI tool used:** Microsoft Copilot (chat, with the assessment PDF attached).
**Scope of AI use:** requirement analysis, design, code, tests, documentation, and review of the implementation against the acceptance criteria.
**Candid summary:** Copilot generated the initial implementation, tests and docs. I (the candidate) ran the tests myself, and directed the review and fix rounds below. No credentials, secrets or personal data were included in any prompt.

> Prompts are quoted verbatim, including typos.

---

## Prompt 1 – Requirement analysis and initial implementation
**Prompt:**
> I have attached the Assesment sheet related to the enrollment of the students. Please scan the doc and implment the code based on that.
> I must follow the below Mandatory checks like
> SOLID,
> Duplication
> Naming Convention
> Secrets
> And few mandatory checks if any to improve the code quality

**AI response (summary):**
- No starter project was supplied, so it used the sheet's fallback: Java 17, in-memory store, small CLI.
- Proposed a split into `Roster` (capacity and waitlist invariants), `EnrollmentService` (workflow with one lock), `EligibilityRule` / `PrerequisiteEligibilityRule` (policy) and `LearnerRepository` (data).
- Proposed the waitlist policy "skip an ineligible learner but keep their place".
- Generated 24 tests, a design spec, README and this record, plus a secret-scan script.

**Decision:** Accepted the design and the skip-and-retain policy.
**Informed:** `domain/*`, `service/*`, `cli/WaitlistCli.java`, initial tests, `docs/DESIGN.md`, `scripts/check-secrets.sh`.
**Verification at this stage:** AI compiled the code and ran the tests with a minimal JUnit stand-in (24 passed) and ran a sample CLI session. Real Maven/JUnit was not available to the AI.

---

## Prompt 2 – Review against the acceptance criteria
**Prompt:**
> Review the implementation against each assessment criterion

**AI response (summary):** Reviewed all 7 acceptance criteria and deliberately broke the code in 5 ways to see whether the tests would catch it. All 5 were caught. It reported these gaps:
1. A new learner could take an open seat ahead of a waitlisted learner who later became eligible.
2. The concurrency test could occasionally pass on broken code (failed in 4 of 5 runs with the lock removed).
3. Lock, try and finally was repeated in three methods.
4. Repository classes sat in the `service` package, and `Roster` was created inside the service.
5. Case-sensitive learner ids were not stated as an assumption.
6. The AI record needed my real prompts and decisions.

It also reported that one of its first checks was invalid (it removed only `lock()`, so everything failed for the wrong reason) and redid it.

**Decision:** Accepted all findings.
**Informed:** the fix round in Prompt 3.
**Verification:** mutation checks run by the AI, described above.

---

## Prompt 3 – Fix the gaps
**Prompt:**
> So can you fix all the gaps to Satisfy all the Acceptance Criteria and mandatory check as well

**AI response (summary) and what changed:**
- `enroll` and `drop` now offer open seats to the earliest eligible waiting learner first, and a public `processWaitlist()` was added.
- `withLock(...)` helper replaced the repeated lock blocks.
- Moved `LearnerRepository` and `InMemoryLearnerRepository` to a `repository` package; `Roster` is now injected into the service.
- Concurrency tests rewritten: 4 scenarios, each repeated 50 times (parallel enrolls, one learner requesting 40 times, parallel drops with FIFO check, mixed enrolls and drops).
- Added 8 tests (32 total), updated README and design spec.

**Decision:** Accepted all changes.
**Informed:** `EnrollmentService.java`, `repository/*`, all test classes, `README.md`, `docs/DESIGN.md`.
**Verification:**
- AI: 32 tests passed with the JUnit stand-in. It re-ran 7 deliberate breakages (no lock, promote last instead of first, no promotion-time eligibility check, no enroll-time prerequisite check, no duplicate-waitlist check, no pre-enroll promotion, lock and unlock removed); each was caught by at least one test, including the lock removal in 5 of 5 runs.
- **Me:** ran `mvn test` on my own machine (see below).

---

## Prompt 4 – Readiness check
**Prompt:**
> so the above zip fil will satisfy all the requirements and the project is ready to push the code to github and submit to the interviewer or did i miss anything in the assement?

**AI response (summary):** Said the code and documents met the criteria but that it was not ready to push until I (1) ran `mvn test` myself, because the AI had not run Maven, (2) replaced the AI-written record with my real prompts and decisions, and (3) checked the rubric file and whether a starter project exists.
**Decision:** Accepted. Ran `mvn test` myself (result below) and requested this rewritten record.
**Informed:** this record and the verification evidence.

---

## Prompt 5 – Verification evidence and this record
**Prompt (second part):** I pasted my own `mvn test` output, then asked for this AI usage record to be rewritten with my real prompts.
**AI response (summary):** Confirmed the output matched the expected test counts and rewrote this file using the prompts above.
**Decision:** Accepted.

Manual CLI run by me (mvn -q compile exec:java, 29 Dec 2026): enroll alice/bob -> ENROLLED;
carol -> WAITLISTED (position 1); erin -> NOT_ELIGIBLE; drop alice -> DROPPED, carol promoted;
repeat drop alice -> NOT_ENROLLED; final state enrolled=[bob, carol], waitlist=[].

---

## Suggestions I rejected or changed
- Rejected: none. Every suggestion above was accepted as proposed; I did not edit the generated code by hand.
- Not used: a Spring Boot REST layer was mentioned by the AI as an option but not built, because the sheet's scope boundaries rule out extra layers.

## Verification evidence
**Run by me (`mvn test`, 29 Dec 2026, finished 22:47 IST):**
```text
Tests run: 32, Failures: 0, Errors: 0, Skipped: 0 - BUILD SUCCESS
  EnrollmentConcurrencyTest 4 | EnrollmentServiceTest 21 | InMemoryLearnerRepositoryTest 1
  PrerequisiteEligibilityRuleTest 3 | RosterTest 3
```

**Secret scan:** `./scripts/check-secrets.sh` was run by the AI in its own environment and reported "No secrets detected." I did not run it myself.

## Limits of the AI's own verification (for the reviewer)
- The AI's first test runs used a JUnit stand-in, not real JUnit; the Maven run above is the authoritative result.
- The mutation checks were run by the AI, not by me. I did not repeat them.
