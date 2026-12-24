package com.northgate.policies;

import static org.assertj.core.api.Assertions.assertThat;

import com.northgate.policies.policy.Term;
import com.northgate.policies.rating.BusinessType;
import com.northgate.policies.rating.Rating;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalculationsTest {

    @ParameterizedTest(name = "{0} {1} -> {2}")
    @CsvSource({
            "OFFICE,      150000.00,  180.00",
            "RETAIL_SHOP, 100000.00,  210.00",
            "RESTAURANT,  100000.00,  340.00",
            "WORKSHOP,    100000.00,  450.00",
            "OFFICE,      500000.00,  600.00",  // at the limit: no loading
            "OFFICE,      500000.01,  660.00",  // just above: 10% on the whole premium
            "WORKSHOP,    2000000.00, 9900.00",
            "OFFICE,      10000.00,   150.00",  // minimum premium
            "OFFICE,      125000.00,  150.00",
            "OFFICE,      125004.17,  150.01",  // 150.005004 rounds half up
    })
    void annualPremium(BusinessType type, BigDecimal insuredValue, BigDecimal expected) {
        assertThat(Rating.annualPremium(type, insuredValue)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "2027-01-10, 2028-01-09",
            "2027-01-01, 2027-12-31",
            "2027-03-01, 2028-02-29",
            "2028-02-29, 2029-02-27", // A3
    })
    void termEndsTheDayBeforeTheAnniversary(LocalDate start, LocalDate end) {
        assertThat(Term.startingOn(start).end()).isEqualTo(end);
    }

    @ParameterizedTest(name = "{0} from {1} -> {2}")
    @CsvSource({
            "120.00,  2027-01-01, 120.00",
            "120.00,  2027-09-23, 32.88",  // 100 days left of 365
            "-120.00, 2027-09-23, -32.88",
            "365.00,  2027-12-31, 1.00",
            "0.00,    2027-06-01, 0.00",
    })
    void proratesByDaysRemaining(BigDecimal annual, LocalDate from, BigDecimal expected) {
        assertThat(Term.startingOn(LocalDate.of(2027, 1, 1)).prorate(annual, from)).isEqualTo(expected);
    }

    @Test
    void leapTermHas366Days() {
        assertThat(Term.startingOn(LocalDate.of(2028, 1, 1))
                .prorate(new BigDecimal("366.00"), LocalDate.of(2028, 12, 31))).isEqualTo("1.00");
    }
}
