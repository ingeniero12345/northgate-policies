# Specification: Northgate small business policies

Written before the implementation. If the code and this document disagree, one of them has a defect.

## 1. Scope

**In:** quotes, review of quotes, issue, endorsement of the insured value, cancellation, policy history, policy search, one error format.

**Out:** authentication and real roles, payments and invoicing, renewals, documents and emails, reversing a cancellation, multiple currencies, business names as managed customers.

## 2. Requirements and acceptance criteria

### R01 Quote
| # | Criterion |
|---|---|
| 1.1 | Office, 100,000.00 gives 120.00. Retail shop, 100,000.00 gives 210.00. Restaurant gives 340.00. Workshop gives 450.00. |
| 1.2 | Office, 500,000.00 gives 600.00 (no loading). Office, 500,000.01 gives 660.00 (loading). |
| 1.3 | Office, 10,000.00 gives 150.00 (minimum), not 12.00. |
| 1.4 | 9,999.99 and 2,000,000.01 are rejected; 10,000.00 and 2,000,000.00 are accepted. More than two decimals is rejected. |
| 1.5 | Start date today and today + 60 are accepted; yesterday and today + 61 are rejected. |
| 1.6 | A quote created on day D can be issued up to and including D + 30, and is expired from D + 31. |

### R02 Issue
| # | Criterion |
|---|---|
| 2.1 | The policy has the premium stored in the quote; it is not recalculated. |
| 2.2 | Issuing creates version 1 and one `ISSUE` movement for the full annual premium. |
| 2.3 | An expired quote returns `QUOTE_EXPIRED` and creates nothing. |
| 2.4 | A second issue returns `QUOTE_ALREADY_ISSUED`. Two simultaneous requests create exactly one policy. |
| 2.5 | A quote whose start date has passed returns `QUOTE_START_DATE_PASSED` (assumption A4). |

### R03 Endorsement
`amount = (new annual premium - annual premium of the latest version) x days remaining / days in term`

Days remaining count from the effective date to the end date, both included.

| # | Criterion |
|---|---|
| 3.1 | 365-day term, 120.00 to 240.00, effective on the first day: +120.00. |
| 3.2 | Same change with 100 days remaining: +32.88. The opposite change: -32.88. |
| 3.3 | An effective date before today, before the start date or after the end date returns `EFFECTIVE_DATE_OUT_OF_RANGE`. |
| 3.4 | It creates a new version and one `ENDORSEMENT` movement, even when the amount is 0.00 (minimum premium on both sides). |
| 3.5 | The same insured value returns `INSURED_VALUE_UNCHANGED`. A cancelled policy returns `POLICY_CANCELLED`; an expired one `POLICY_EXPIRED`. |
| 3.6 | An effective date earlier than the latest version returns `CHANGE_OUT_OF_ORDER` (assumption A6). |

### R04 Cancellation
`amount = -(annual premium of the latest version) x days remaining / days in term`

| # | Criterion |
|---|---|
| 4.1 | Effective on the first day: refund of the whole premium. On the last day: one day of premium. |
| 4.2 | It creates one `CANCELLATION` movement with a negative amount. |
| 4.3 | A second cancellation, or an endorsement after it, returns `POLICY_CANCELLED`. |
| 4.4 | Date limits and ordering are those of 3.3 and 3.6. |

### R05 History
| # | Criterion |
|---|---|
| 5.1 | The policy shows every version (number, effective date, insured value, annual premium) and every movement (type, effective date, amount, who, when, why). |
| 5.2 | The premium in force is the annual premium of the version that applies today. A future endorsement does not change it until its date. Before the start date it is that of version 1. |
| 5.3 | The premium in force is 0.00 once the cancellation date is reached or the policy has expired. |

### R06 Search
| # | Criterion |
|---|---|
| 6.1 | One text box matches part of the policy number or the business name, ignoring case. `%` and `_` are ordinary characters. |
| 6.2 | The status filter accepts `ACTIVE`, `CANCELLED`, `EXPIRED`, and combines with the text. |
| 6.3 | Results are paginated, newest first, 10 per page by default and 100 at most, with the total count. |

### R07 Review of quotes
**Rule:** a quote needs review when its insured value is **above** the review limit of its business type.

| Office | Retail shop | Restaurant | Workshop |
|---:|---:|---:|---:|
| 1,000,000 | 750,000 | 500,000 | 400,000 |

**Why:** the insured value is the most Northgate can lose on one policy, and the rate is its own measure of how likely a loss is. The limit therefore falls as the rate rises. A single limit would either flood reviewers with offices or let large workshops through. The figures are a starting proposal for Northgate's underwriters to confirm.

| # | Criterion |
|---|---|
| 7.1 | Workshop 400,000.00 needs no review; 400,000.01 does. |
| 7.2 | The agent sees that a review is needed, and the reason, as soon as the quote is created. The limits are visible on the quote form. |
| 7.3 | Issuing a pending quote returns `QUOTE_REVIEW_PENDING`; a rejected one returns `QUOTE_REJECTED`. |
| 7.4 | A decision (approve or reject) needs a reason, and records who and when. It is final: a second one returns `QUOTE_NOT_PENDING_REVIEW`. |
| 7.5 | The reviewer cannot be the agent who created the quote: `REVIEWER_IS_CREATOR`. |

**How to change the rule:** the limits are configuration, `northgate.review-limits` in `application.yml`, or an environment variable such as `NORTHGATE_REVIEWLIMITS_WORKSHOP=300000`, followed by a restart. No code change; the frontend reads the limits from the API. Existing quotes keep the outcome and reason stored when they were created. A rule on something other than type and value needs a change in one class, `ReviewPolicy`.

### NFR1 Traceability
| # | Criterion |
|---|---|
| N1.1 | Each movement stores agent, timestamp and reason; none can be empty. For an issue the reason is generated from the quote number. |
| N1.2 | No endpoint changes or deletes movements, and the database rejects `UPDATE` and `DELETE` on them and on versions. |
| N1.3 | The change and its movement are saved in one transaction. |

### NFR2 Errors
| # | Criterion |
|---|---|
| N2.1 | Every 4xx/5xx has the format of section 5, including malformed JSON and unknown routes. |
| N2.2 | The frontend shows field errors next to the field and business errors as a sentence the agent can act on. Nothing typed is lost. |

## 3. Assumptions

| # | Assumption |
|---|---|
| A1 | Amounts are rounded once, at the end, to two decimals, half up. |
| A2 | "Today" is the date in `Europe/Madrid` (configurable), decided by the server. |
| A3 | A term starting on 29 February ends on 27 February: the anniversary is taken as 28 February. |
| A4 | A valid quote cannot be issued after its start date, because it would cover days already past. The agent creates a new quote. |
| A5 | Cancelling takes effect on the status immediately, even with a future date. The premium stays in force until that date. |
| A6 | Changes are entered in date order. Inserting one before an existing later change would require recalculating movements that cannot be altered. |
| A7 | A policy issued with a future start date is `ACTIVE`. |
| A8 | The agent name is declared, not verified, because authentication is out of scope. |
| A9 | The minimum of 150.00 applies to the annual premium, not to a prorated amount. |

**Open question for the business:** an endorsement can raise a policy above its review limit without a review, because R07 only mentions quotes. This version allows it.

## 4. Statuses

- **Quote:** `READY`, `PENDING_REVIEW`, `REJECTED`, `ISSUED`, `EXPIRED`. `ISSUED` and `REJECTED` take precedence over `EXPIRED`.
- **Policy:** `ACTIVE`, `CANCELLED`, `EXPIRED`. Expiry is calculated from the date, never stored, so no nightly job is needed.

## 5. Contract

Base path `/api`, JSON. Dates `YYYY-MM-DD`, timestamps ISO 8601 UTC, amounts as numbers in euros. Every `POST` requires the header `X-Agent`: the agent name, 1 to 80 characters, percent-encoded UTF-8 (headers cannot carry every alphabet).

| Method and path | Body or query | Success |
|---|---|---|
| `GET /reference` | | 200: `today`, `maxStartDate`, `minInsuredValue`, `maxInsuredValue`, `businessTypes[]` (`code`, `label`, `rate`, `reviewLimit`) |
| `POST /quotes` | `businessName`, `businessType`, `insuredValue`, `startDate` | 201 Quote |
| `GET /quotes` | `status?`, `page`, `size` | 200 Page of Quote |
| `GET /quotes/{id}` | | 200 Quote |
| `POST /quotes/{id}/review` | `decision` (`APPROVE`/`REJECT`), `reason` | 200 Quote |
| `POST /quotes/{id}/issue` | | 201 Policy |
| `GET /policies` | `q?`, `status?`, `page`, `size` | 200 Page of PolicySummary |
| `GET /policies/{policyNumber}` | | 200 Policy |
| `POST /policies/{policyNumber}/endorsements` | `insuredValue`, `effectiveDate`, `reason` | 201 Policy |
| `POST /policies/{policyNumber}/cancellation` | `effectiveDate`, `reason` | 201 Policy |

`businessType`: `OFFICE`, `RETAIL_SHOP`, `RESTAURANT`, `WORKSHOP`. `page` starts at 0.

```json
// Quote
{ "id": 1, "businessName": "Taller Sol", "businessType": "WORKSHOP", "insuredValue": 450000.00,
  "startDate": "2027-01-10", "annualPremium": 2025.00, "status": "PENDING_REVIEW",
  "createdBy": "ana", "createdAt": "2026-12-23T10:00:00Z", "validUntil": "2027-01-22",
  "reviewReason": "Insured value is above the 400,000.00 review limit for Workshop",
  "reviewedBy": null, "reviewedAt": null, "reviewComment": null, "policyNumber": null }

// Policy
{ "policyNumber": "NC-000001", "quoteId": 1, "businessName": "Taller Sol", "businessType": "WORKSHOP",
  "status": "ACTIVE", "startDate": "2027-01-10", "endDate": "2028-01-09", "cancelledFrom": null,
  "insuredValue": 450000.00, "premiumInForce": 2025.00,
  "versions":  [ { "number": 1, "effectiveDate": "2027-01-10", "insuredValue": 450000.00, "annualPremium": 2025.00 } ],
  "movements": [ { "id": 1, "type": "ISSUE", "effectiveDate": "2027-01-10", "amount": 2025.00,
                   "recordedBy": "ana", "recordedAt": "2026-12-23T10:05:00Z", "reason": "Issued from quote 1" } ] }

// Page
{ "items": [], "page": 0, "size": 10, "total": 0 }
```

`insuredValue` of a policy is that of the version that applies today. PolicySummary has `policyNumber`, `businessName`, `businessType`, `status`, `startDate`, `endDate`.

### Errors
RFC 9457, `application/problem+json`, with `type` omitted (it means `about:blank`), plus `code` (stable, for programs) and `errors` (only for field failures):

```json
{ "title": "Bad Request", "status": 400, "instance": "/api/quotes",
  "detail": "Some fields are not valid.", "code": "VALIDATION_FAILED",
  "errors": [ { "field": "insuredValue", "message": "must be between 10,000.00 and 2,000,000.00" } ] }
```

| Status | Codes |
|---|---|
| 400 | `VALIDATION_FAILED`, `MALFORMED_REQUEST`, `AGENT_REQUIRED` |
| 404 | `QUOTE_NOT_FOUND`, `POLICY_NOT_FOUND`, `NOT_FOUND` |
| 405, 415 and other protocol errors | `HTTP_ERROR` |
| 409 (state does not allow it) | `QUOTE_EXPIRED`, `QUOTE_ALREADY_ISSUED`, `QUOTE_START_DATE_PASSED`, `QUOTE_REVIEW_PENDING`, `QUOTE_REJECTED`, `QUOTE_NOT_PENDING_REVIEW`, `REVIEWER_IS_CREATOR`, `POLICY_CANCELLED`, `POLICY_EXPIRED` |
| 422 (the values break a rule) | `EFFECTIVE_DATE_OUT_OF_RANGE`, `CHANGE_OUT_OF_ORDER`, `INSURED_VALUE_UNCHANGED` |
| 500 | `INTERNAL_ERROR`, with no internal detail |

## 6. Design

- **Backend:** Spring Boot, packages `quote`, `policy`, `rating`, `common`. Calculations are plain classes with no framework, so they are tested without starting the application.
- **Persistence:** H2 in a file, schema managed by Flyway, plain SQL through `JdbcClient`. The data is relational and needs transactions, unique constraints and row locks; H2 gives those with nothing to install. For production: PostgreSQL, rewriting the immutability trigger.
- **Concurrency:** issue, review, endorsement and cancellation lock the quote or policy row first. A unique constraint on the quote id is the second barrier.
- **Frontend:** Angular standalone components with signals. It never calculates premiums; the API is the only source of amounts.
