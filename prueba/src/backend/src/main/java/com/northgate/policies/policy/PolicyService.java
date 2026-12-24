package com.northgate.policies.policy;

import com.northgate.policies.common.Agent;
import com.northgate.policies.common.ApiException;
import com.northgate.policies.common.ErrorCode;
import com.northgate.policies.common.Page;
import com.northgate.policies.policy.Policy.MovementType;
import com.northgate.policies.policy.Policy.Version;
import com.northgate.policies.quote.Quote;
import com.northgate.policies.quote.QuoteService;
import com.northgate.policies.rating.Rating;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Every change writes its premium movement in the same transaction (NFR1). */
@Service
class PolicyService {

    private final PolicyRepository policies;
    private final QuoteService quotes;
    private final Clock clock;

    PolicyService(PolicyRepository policies, QuoteService quotes, Clock clock) {
        this.policies = policies;
        this.quotes = quotes;
        this.clock = clock;
    }

    @Transactional
    public Policy issue(long quoteId, Agent agent) {
        Quote quote = quotes.lockIssuable(quoteId);
        Term term = Term.startingOn(quote.startDate());
        String policyNumber = policies.insert(quote, term);
        policies.addVersion(policyNumber,
                new Version(1, term.start(), quote.insuredValue(), quote.annualPremium()));
        policies.addMovement(policyNumber, MovementType.ISSUE, term.start(), quote.annualPremium(),
                agent.name(), clock.instant(), "Issued from quote " + quote.id());
        return get(policyNumber);
    }

    @Transactional
    public Policy endorse(String policyNumber, BigDecimal insuredValue, LocalDate effectiveDate, String reason,
            Agent agent) {
        Policy policy = lockChangeable(policyNumber, effectiveDate);
        Version latest = policy.latestVersion();
        if (insuredValue.compareTo(latest.insuredValue()) == 0) {
            throw new ApiException(ErrorCode.INSURED_VALUE_UNCHANGED,
                    "The policy already has this insured value. Enter a different one.");
        }
        BigDecimal annualPremium = Rating.annualPremium(policy.businessType(), insuredValue);
        BigDecimal amount = policy.term().prorate(annualPremium.subtract(latest.annualPremium()), effectiveDate);
        policies.addVersion(policyNumber,
                new Version(latest.number() + 1, effectiveDate, insuredValue, annualPremium));
        policies.addMovement(policyNumber, MovementType.ENDORSEMENT, effectiveDate, amount,
                agent.name(), clock.instant(), reason.strip());
        return get(policyNumber);
    }

    @Transactional
    public Policy cancel(String policyNumber, LocalDate effectiveDate, String reason, Agent agent) {
        Policy policy = lockChangeable(policyNumber, effectiveDate);
        BigDecimal refund = policy.term().prorate(policy.latestVersion().annualPremium(), effectiveDate);
        policies.cancel(policyNumber, effectiveDate);
        policies.addMovement(policyNumber, MovementType.CANCELLATION, effectiveDate, refund.negate(),
                agent.name(), clock.instant(), reason.strip());
        return get(policyNumber);
    }

    @Transactional(readOnly = true)
    public Policy get(String policyNumber) {
        return policies.find(policyNumber, LocalDate.now(clock)).orElseThrow(
                () -> new ApiException(ErrorCode.POLICY_NOT_FOUND, "Policy " + policyNumber + " does not exist."));
    }

    @Transactional(readOnly = true)
    public Page<PolicySummary> search(String text, PolicyStatus status, Page.Request page) {
        return policies.search(text, status, page, LocalDate.now(clock));
    }

    /** Locks the policy and checks the rules shared by endorsements and cancellations. */
    private Policy lockChangeable(String policyNumber, LocalDate effectiveDate) {
        policies.lock(policyNumber);
        Policy policy = get(policyNumber);
        if (policy.status() == PolicyStatus.CANCELLED) {
            throw new ApiException(ErrorCode.POLICY_CANCELLED,
                    "This policy is cancelled from " + policy.cancelledFrom() + " and cannot be changed.");
        }
        if (policy.status() == PolicyStatus.EXPIRED) {
            throw new ApiException(ErrorCode.POLICY_EXPIRED,
                    "This policy ended on " + policy.term().end() + " and cannot be changed.");
        }
        LocalDate today = LocalDate.now(clock);
        LocalDate earliest = today.isAfter(policy.term().start()) ? today : policy.term().start();
        if (effectiveDate.isBefore(earliest) || !policy.term().contains(effectiveDate)) {
            throw new ApiException(ErrorCode.EFFECTIVE_DATE_OUT_OF_RANGE,
                    "The effective date must be between " + earliest + " and " + policy.term().end() + ".");
        }
        LocalDate lastChange = policy.latestVersion().effectiveDate();
        if (effectiveDate.isBefore(lastChange)) {
            throw new ApiException(ErrorCode.CHANGE_OUT_OF_ORDER,
                    "This policy already has a change effective on " + lastChange + ". Use that date or a later one.");
        }
        return policy;
    }
}
