package com.northgate.policies.policy;

import com.northgate.policies.rating.BusinessType;
import java.time.LocalDate;

public record PolicySummary(String policyNumber, String businessName, BusinessType businessType,
        PolicyStatus status, LocalDate startDate, LocalDate endDate) {
}
