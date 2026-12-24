package com.northgate.policies.quote;

import com.northgate.policies.rating.BusinessType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record Quote(long id, String businessName, BusinessType businessType, BigDecimal insuredValue,
        LocalDate startDate, BigDecimal annualPremium, QuoteStatus status, String createdBy, Instant createdAt,
        LocalDate validUntil, String reviewReason, String reviewedBy, Instant reviewedAt, String reviewComment,
        String policyNumber) {
}
