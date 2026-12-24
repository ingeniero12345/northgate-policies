package com.northgate.policies.rating;

import java.math.BigDecimal;

public enum BusinessType {
    OFFICE("Office", "1.20"),
    RETAIL_SHOP("Retail shop", "2.10"),
    RESTAURANT("Restaurant", "3.40"),
    WORKSHOP("Workshop", "4.50");

    private final String label;
    private final BigDecimal rate;

    BusinessType(String label, String rate) {
        this.label = label;
        this.rate = new BigDecimal(rate);
    }

    public String label() {
        return label;
    }

    /** Rate per 1,000 of insured value. */
    public BigDecimal rate() {
        return rate;
    }
}
