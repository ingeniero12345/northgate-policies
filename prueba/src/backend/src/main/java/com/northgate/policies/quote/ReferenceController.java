package com.northgate.policies.quote;

import com.northgate.policies.rating.BusinessType;
import com.northgate.policies.rating.Rating;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Limits and rates the frontend shows, so that it does not keep its own copy. */
@RestController
class ReferenceController {

    record TypeInfo(BusinessType code, String label, BigDecimal rate, BigDecimal reviewLimit) {
    }

    record Reference(LocalDate today, LocalDate maxStartDate, BigDecimal minInsuredValue,
            BigDecimal maxInsuredValue, List<TypeInfo> businessTypes) {
    }

    private final ReviewPolicy reviewPolicy;
    private final Clock clock;

    ReferenceController(ReviewPolicy reviewPolicy, Clock clock) {
        this.reviewPolicy = reviewPolicy;
        this.clock = clock;
    }

    @GetMapping("/api/reference")
    Reference reference() {
        LocalDate today = LocalDate.now(clock);
        return new Reference(today, today.plusDays(QuoteService.MAX_DAYS_AHEAD),
                new BigDecimal(Rating.MIN_INSURED_VALUE), new BigDecimal(Rating.MAX_INSURED_VALUE),
                Stream.of(BusinessType.values())
                        .map(t -> new TypeInfo(t, t.label(), t.rate(), reviewPolicy.limitFor(t)))
                        .toList());
    }
}
