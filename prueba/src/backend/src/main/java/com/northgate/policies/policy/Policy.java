package com.northgate.policies.policy;

import com.northgate.policies.rating.BusinessType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** A policy with its history. Versions are ordered by number, which is also date order (A6). */
public record Policy(long id, String policyNumber, long quoteId, String businessName, BusinessType businessType,
        PolicyStatus status, Term term, LocalDate cancelledFrom, List<Version> versions, List<Movement> movements) {

    public record Version(int number, LocalDate effectiveDate, BigDecimal insuredValue, BigDecimal annualPremium) {
    }

    public enum MovementType { ISSUE, ENDORSEMENT, CANCELLATION }

    public record Movement(long id, MovementType type, LocalDate effectiveDate, BigDecimal amount,
            String recordedBy, Instant recordedAt, String reason) {
    }

    public Version latestVersion() {
        return versions.get(versions.size() - 1);
    }

    /** The version that applies on a date; before the term starts, the first one. */
    public Version versionOn(LocalDate date) {
        Version current = versions.get(0);
        for (Version version : versions) {
            if (!version.effectiveDate().isAfter(date)) {
                current = version;
            }
        }
        return current;
    }

    public BigDecimal premiumInForceOn(LocalDate date) {
        boolean ended = date.isAfter(term.end()) || (cancelledFrom != null && !date.isBefore(cancelledFrom));
        return ended ? new BigDecimal("0.00") : versionOn(date).annualPremium();
    }
}
