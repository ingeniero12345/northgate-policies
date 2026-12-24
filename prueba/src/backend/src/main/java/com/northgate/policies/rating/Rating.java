package com.northgate.policies.rating;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** The rating rules. Rounds once, at the end (A1). */
public final class Rating {

    public static final String MIN_INSURED_VALUE = "10000.00";
    public static final String MAX_INSURED_VALUE = "2000000.00";

    private static final BigDecimal LARGE_VALUE = new BigDecimal("500000");
    private static final BigDecimal LARGE_VALUE_LOADING = new BigDecimal("1.10");
    private static final BigDecimal MINIMUM_PREMIUM = new BigDecimal("150.00");

    private Rating() {
    }

    public static BigDecimal annualPremium(BusinessType type, BigDecimal insuredValue) {
        BigDecimal premium = insuredValue.movePointLeft(3).multiply(type.rate());
        if (insuredValue.compareTo(LARGE_VALUE) > 0) {
            premium = premium.multiply(LARGE_VALUE_LOADING);
        }
        return premium.setScale(2, RoundingMode.HALF_UP).max(MINIMUM_PREMIUM);
    }
}
