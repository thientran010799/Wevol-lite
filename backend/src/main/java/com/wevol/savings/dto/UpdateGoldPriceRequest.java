package com.wevol.savings.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record UpdateGoldPriceRequest(
        @NotNull(message = "Price is required")
        @Positive(message = SavingsRules.PRICE_MESSAGE)
        @DecimalMax(value = SavingsRules.MAX_PRICE, message = SavingsRules.PRICE_MESSAGE)
        @Digits(integer = 10, fraction = 0, message = SavingsRules.PRICE_MESSAGE)
        BigDecimal pricePerChi
) {}
