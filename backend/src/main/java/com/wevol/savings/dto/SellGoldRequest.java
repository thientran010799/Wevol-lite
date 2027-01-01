package com.wevol.savings.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SellGoldRequest(
        @NotNull(message = "Quantity is required")
        @Positive(message = SavingsRules.QUANTITY_MESSAGE)
        @DecimalMax(value = SavingsRules.MAX_QUANTITY, message = SavingsRules.QUANTITY_MESSAGE)
        @Digits(integer = 5, fraction = 2, message = SavingsRules.QUANTITY_MESSAGE)
        BigDecimal quantityChi,

        @NotNull(message = "Sell date is required")
        @DateBetween
        @JsonFormat(lenient = OptBoolean.FALSE)
        LocalDate sellDate,

        @NotNull(message = "Sell price is required")
        @Positive(message = SavingsRules.PRICE_MESSAGE)
        @DecimalMax(value = SavingsRules.MAX_PRICE, message = SavingsRules.PRICE_MESSAGE)
        @Digits(integer = 10, fraction = 0, message = SavingsRules.PRICE_MESSAGE)
        BigDecimal sellPricePerChi,

        @NotNull(message = "Version is required")
        @Digits(integer = 19, fraction = 0, message = SavingsRules.VERSION_MESSAGE)
        BigDecimal version
) {}
