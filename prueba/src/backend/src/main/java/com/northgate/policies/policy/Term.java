package com.northgate.policies.policy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** A 12-month term, both dates included. */
public record Term(LocalDate start, LocalDate end) {

    public static Term startingOn(LocalDate start) {
        return new Term(start, start.plusYears(1).minusDays(1));
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(start) && !date.isAfter(end);
    }

    /** The part of an annual amount that corresponds to the days from the given date to the end. */
    public BigDecimal prorate(BigDecimal annualAmount, LocalDate from) {
        return annualAmount.multiply(BigDecimal.valueOf(daysFrom(from)))
                .divide(BigDecimal.valueOf(daysFrom(start)), 2, RoundingMode.HALF_UP);
    }

    private long daysFrom(LocalDate date) {
        return ChronoUnit.DAYS.between(date, end) + 1;
    }
}
