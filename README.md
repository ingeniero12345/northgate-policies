# Technical Assessment — Submission

This repository is your submission. Fill in this README, the questionnaire answers, and the technical exercise, then send us the repository URL.

## Before you start

- **The repository will be public.** Do not include any confidential information, in particular nothing that belongs to your current or previous employers.
- **Do not include your CV** or personal data (phone, address, national ID). Your CV is sent to us separately.
- **AI use.** The questionnaire is solved individually and without AI tools. The technical exercise requires AI tools, working from a specification. Declare what you used in the sections below.
- You are responsible for everything you deliver. In the interview you will be asked to explain it.

## What to deliver and where

| Part | Where | Indicative time |
|------|-------|-----------------|
| Questionnaire (16 scenarios) | Answers go in `cuestionario/respuestas.md`; the scenarios are in `cuestionario/PREGUNTAS.md` | 2-3 hours |
| Technical exercise | Statement in `prueba/ENUNCIADO.md`; your specification in `prueba/especificacion/`, backend code in `prueba/src/backend/`, frontend code in `prueba/src/frontend/`, tests in `prueba/tests/` | about 4 hours |
| This README | Complete every section below | included above |
| **Total** | | **about 6-7 hours** |

Use your own pace: commit as you work. Your commit history is part of what we read.

---

## AI tools used

List every AI tool you used (name, model or version if known) and for what: specification, code, tests, questionnaire, review.

- **Claude Code with Claude Opus 5.6:** specification, code, tests and the draft of this README for the technical exercise.
- **Questionnaire:** the decisions and reasoning are mine. I used an AI tool only to translate or correct the English. Claude Code only committed and pushed the file.

## Specification summary

Summarize your specification for the technical exercise: scope, the main requirements, and the assumptions you made.

Full text: [`prueba/especificacion/ESPECIFICACION.md`](prueba/especificacion/ESPECIFICACION.md). It was committed before the code.

- **Scope:** quote, review, issue, endorsement, cancellation, history and search (R01 to R07), with traceability and one error format. Authentication, payments, renewals and documents are out.
- **Review rule (R07):** a quote needs the approval of another agent when its insured value is above a limit that falls as the rate of the business type rises: office 1,000,000; retail shop 750,000; restaurant 500,000; workshop 400,000. The limits are configuration.
- **Main assumptions:**
  - A quote cannot be issued after its start date, because it would cover days already past.
  - Changes to a policy are entered in date order.
  - A cancellation changes the status immediately, but the premium stays in force until its effective date.
  - Amounts are rounded once, half up.

## Decisions taken

The significant decisions you made, and why.

| Decision | Why |
|---|---|
| H2 in a file, with Flyway migrations | The data is relational and needs transactions, unique constraints and row locks. H2 gives them with nothing to install. |
| The database rejects changes to movements and versions | "Cannot be altered" should not depend on every future developer remembering it. |
| Row lock plus a unique constraint on the quote | Two simultaneous issues create one policy; a test runs eight at once. |
| Expiry is calculated, not stored | No nightly job, and no status that is wrong until it runs. |
| Plain SQL with `JdbcClient` | Few tables, explicit locks and insert-only history. |
| The frontend never calculates premiums | The problem to solve is numbers that disagree; there is one place that calculates. |
| Problem Details (RFC 9457) with a stable `code` | A standard format that programs can read, with a sentence the agent can act on. |

## Options discarded

What you considered and rejected, and the reason.

- **JPA/Hibernate:** dirty checking and cascades add little when history is only inserted.
- **PostgreSQL in Docker:** the better choice for production, but it adds a requirement to run the exercise.
- **Event sourcing:** versions and movements already give the history that is asked for.
- **One review limit for every business type:** it ignores that a workshop is almost four times as risky as an office by Northgate's own rates.
- **Changes in any date order:** they would require recalculating movements that cannot be altered.
- **A state management library in Angular:** no state is shared between screens except the agent name.

## Corrections made to AI output

Concrete cases where AI-generated output was wrong, incomplete, or contradicted your specification, what you did about it, and how you detected it.

| What was wrong | How it was detected | Correction |
|---|---|---|
| Unknown routes returned an error without `code`, against NFR2 | The test `everyFailureHasTheSameFormat` failed | The handler now reads the problem from the exception when Spring passes no body |
| The specification showed `"type": "about:blank"`, which the API does not send | Comparing real responses with the contract | The contract now says it is omitted |
| The first contract sent the agent name as a raw header, which fails with some alphabets | Review of the contract while writing the backend | The name is percent-encoded; a test uses "José" |

## How to run the tests

How to run the backend tests, the frontend tests, and any integration tests.

How to run the backend and the frontend **together**, step by step, from a clean checkout.

Requirements: JDK 17 or later with `JAVA_HOME` set, and Node.js 22.22.3+ or 24.15+. Maven is downloaded by the wrapper. On Windows `cmd` or PowerShell, use `.\mvnw.cmd` instead of `./mvnw`.

**Backend tests** (unit and integration, 50):

```bash
cd prueba/src/backend
./mvnw test
```

**Frontend tests** (8):

```bash
cd prueba/src/frontend
npm ci
npm test -- --watch=false
```

**Run both together**, in two terminals from the root:

```bash
cd prueba/src/backend
./mvnw spring-boot:run        # http://localhost:8080
```

```bash
cd prueba/src/frontend
npm ci
npm start                     # http://localhost:4200, forwards /api to the backend
```

Open http://localhost:4200 and type an agent name at the top right. To try the review, quote a workshop for 450,000, then change the agent name before approving. To start with no data, stop the backend and delete `prueba/src/backend/data`.

## Observations

Known limits of your solution, what you would do with more time, and anything else the reader should know.

**Known limits**

- The agent name is declared, not verified, so the rule that a reviewer must be another agent depends on real authentication.
- An endorsement can raise a policy above its review limit without a review. The requirements only mention quotes; it is an open question for the business.
- A policy with a future endorsement cannot be cancelled before the date of that endorsement.
- The immutability trigger is specific to H2, and a database administrator could still remove it.
- The amount of an endorsement or a refund is shown after saving, not before.

**With more time:** a preview of the amount before confirming, automated browser tests, PostgreSQL with Testcontainers, a CI pipeline, and authentication with an underwriter role.
