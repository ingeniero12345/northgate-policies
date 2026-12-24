package com.northgate.policies.common;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("northgate")
public record NorthgateProperties(@NotNull ZoneId zone, @NotNull @Valid ReviewLimits reviewLimits) {

    public record ReviewLimits(
            @NotNull @PositiveOrZero BigDecimal office,
            @NotNull @PositiveOrZero BigDecimal retailShop,
            @NotNull @PositiveOrZero BigDecimal restaurant,
            @NotNull @PositiveOrZero BigDecimal workshop) {
    }
}
