package com.northgate.policies.quote;

import com.northgate.policies.common.Agent;
import com.northgate.policies.common.ApiException;
import com.northgate.policies.common.ErrorCode;
import com.northgate.policies.common.Page;
import com.northgate.policies.rating.BusinessType;
import com.northgate.policies.rating.Rating;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuoteService {

    static final int MAX_DAYS_AHEAD = 60;
    private static final int VALID_DAYS = 30;

    private final QuoteRepository quotes;
    private final ReviewPolicy reviewPolicy;
    private final Clock clock;

    QuoteService(QuoteRepository quotes, ReviewPolicy reviewPolicy, Clock clock) {
        this.quotes = quotes;
        this.reviewPolicy = reviewPolicy;
        this.clock = clock;
    }

    @Transactional
    public Quote create(String businessName, BusinessType type, BigDecimal insuredValue, LocalDate startDate,
            Agent agent) {
        LocalDate today = LocalDate.now(clock);
        if (startDate.isBefore(today) || startDate.isAfter(today.plusDays(MAX_DAYS_AHEAD))) {
            throw ApiException.invalidField("startDate",
                    "must be between " + today + " and " + today.plusDays(MAX_DAYS_AHEAD));
        }
        long id = quotes.insert(businessName.strip(), type, insuredValue, startDate,
                Rating.annualPremium(type, insuredValue), today.plusDays(VALID_DAYS), agent.name(), clock.instant(),
                reviewPolicy.reasonToReview(type, insuredValue).orElse(null));
        return get(id);
    }

    @Transactional(readOnly = true)
    public Quote get(long id) {
        return quotes.find(id, LocalDate.now(clock)).orElseThrow(
                () -> new ApiException(ErrorCode.QUOTE_NOT_FOUND, "Quote " + id + " does not exist."));
    }

    @Transactional(readOnly = true)
    public Page<Quote> list(QuoteStatus status, Page.Request page) {
        return quotes.list(status, page, LocalDate.now(clock));
    }

    @Transactional
    public Quote review(long id, boolean approve, String comment, Agent reviewer) {
        quotes.lock(id);
        Quote quote = get(id);
        if (quote.status() != QuoteStatus.PENDING_REVIEW) {
            throw new ApiException(ErrorCode.QUOTE_NOT_PENDING_REVIEW, "This quote is not waiting for a review.");
        }
        if (quote.createdBy().equalsIgnoreCase(reviewer.name())) {
            throw new ApiException(ErrorCode.REVIEWER_IS_CREATOR,
                    "You created this quote, so another agent must review it.");
        }
        quotes.recordReview(id, approve, reviewer.name(), clock.instant(), comment.strip());
        return get(id);
    }

    /** Locks the quote and returns it only if a policy can be issued from it now. */
    @Transactional
    public Quote lockIssuable(long id) {
        quotes.lock(id);
        Quote quote = get(id);
        switch (quote.status()) {
            case ISSUED -> throw new ApiException(ErrorCode.QUOTE_ALREADY_ISSUED,
                    "This quote was already issued as policy " + quote.policyNumber() + ".");
            case REJECTED -> throw new ApiException(ErrorCode.QUOTE_REJECTED,
                    "This quote was rejected in review and cannot be issued.");
            case EXPIRED -> throw new ApiException(ErrorCode.QUOTE_EXPIRED,
                    "This quote expired on " + quote.validUntil() + ". Create a new quote.");
            case PENDING_REVIEW -> throw new ApiException(ErrorCode.QUOTE_REVIEW_PENDING,
                    "This quote must be reviewed by another agent before it can be issued.");
            case READY -> {
                if (quote.startDate().isBefore(LocalDate.now(clock))) {
                    throw new ApiException(ErrorCode.QUOTE_START_DATE_PASSED,
                            "The start date " + quote.startDate() + " has passed. Create a new quote.");
                }
            }
        }
        return quote;
    }
}
