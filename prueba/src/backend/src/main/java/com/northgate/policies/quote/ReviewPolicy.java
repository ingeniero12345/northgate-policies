package com.northgate.policies.quote;

import com.northgate.policies.common.NorthgateProperties;
import com.northgate.policies.rating.BusinessType;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Decides which quotes a person must review (R07). The limits come from configuration. */
@Component
public class ReviewPolicy {

    private final NorthgateProperties.ReviewLimits limits;

    public ReviewPolicy(NorthgateProperties properties) {
        this.limits = properties.reviewLimits();
    }

    public BigDecimal limitFor(BusinessType type) {
        return switch (type) {
            case OFFICE -> limits.office();
            case RETAIL_SHOP -> limits.retailShop();
            case RESTAURANT -> limits.restaurant();
            case WORKSHOP -> limits.workshop();
        };
    }

    /** The reason for the review, or empty when none is needed. */
    public Optional<String> reasonToReview(BusinessType type, BigDecimal insuredValue) {
        BigDecimal limit = limitFor(type);
        return insuredValue.compareTo(limit) > 0
                ? Optional.of(String.format(Locale.ROOT, "Insured value is above the %,.2f review limit for %s",
                        limit, type.label()))
                : Optional.empty();
    }
}
