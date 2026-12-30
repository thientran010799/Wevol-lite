package com.wevol.savings.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Replaces every editable field; an omitted optional field is cleared. */
public record UpdateGoldHoldingRequest(
        @NotNull(message = "Gold type is required")
        @Pattern(regexp = SavingsRules.GOLD_TYPES, message = SavingsRules.GOLD_TYPES_MESSAGE)
        String goldType,

        @NotNull(message = "Quantity is required")
        @Positive(message = SavingsRules.QUANTITY_MESSAGE)
        @DecimalMax(value = SavingsRules.MAX_QUANTITY, message = SavingsRules.QUANTITY_MESSAGE)
        @Digits(integer = 5, fraction = 2, message = SavingsRules.QUANTITY_MESSAGE)
        BigDecimal quantityChi,

        @NotNull(message = "Buy price is required")
        @Positive(message = SavingsRules.PRICE_MESSAGE)
        @DecimalMax(value = SavingsRules.MAX_PRICE, message = SavingsRules.PRICE_MESSAGE)
        @Digits(integer = 10, fraction = 0, message = SavingsRules.PRICE_MESSAGE)
        BigDecimal buyPricePerChi,

        @NotNull(message = "Buy date is required")
        @DateBetween
        @JsonFormat(lenient = OptBoolean.FALSE)
        LocalDate buyDate,

        @Size(max = 255, message = "Shop must be at most 255 characters")
        @Pattern(regexp = SavingsRules.TEXT, message = SavingsRules.TEXT_MESSAGE)
        String shop,

        @Size(max = 1000, message = "Note must be at most 1000 characters")
        @Pattern(regexp = SavingsRules.TEXT, message = SavingsRules.TEXT_MESSAGE)
        String note,

        @NotNull(message = "Version is required")
        @Digits(integer = 19, fraction = 0, message = SavingsRules.VERSION_MESSAGE)
        BigDecimal version
) {
    public UpdateGoldHoldingRequest {
        shop = SavingsRules.clean(shop);
        note = SavingsRules.clean(note);
    }
}
