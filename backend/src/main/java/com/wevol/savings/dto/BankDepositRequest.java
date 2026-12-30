package com.wevol.savings.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Body for creating and for replacing a deposit; an omitted optional field is cleared. */
public record BankDepositRequest(
        @NotNull(message = "Bank name is required")
        @Size(max = 255, message = "Bank name must be at most 255 characters")
        @Pattern(regexp = SavingsRules.TEXT, message = SavingsRules.TEXT_MESSAGE)
        String bankName,

        @Size(max = 4, message = "Only the last 4 characters of the account number are accepted")
        @Pattern(regexp = SavingsRules.TEXT, message = SavingsRules.TEXT_MESSAGE)
        String accountLast4,

        @NotNull(message = "Principal is required")
        @Positive(message = SavingsRules.PRINCIPAL_MESSAGE)
        @DecimalMax(value = SavingsRules.MAX_PRINCIPAL, message = SavingsRules.PRINCIPAL_MESSAGE)
        @Digits(integer = 12, fraction = 0, message = SavingsRules.PRINCIPAL_MESSAGE)
        BigDecimal principal,

        @NotNull(message = "Annual rate is required")
        @Positive(message = SavingsRules.RATE_MESSAGE)
        @DecimalMax(value = "100", message = SavingsRules.RATE_MESSAGE)
        @Digits(integer = 3, fraction = 2, message = SavingsRules.RATE_MESSAGE)
        BigDecimal annualRate,

        // Not an Integer: Jackson would silently cut 6.5 to 6.
        @NotNull(message = "Term is required")
        @Min(value = 1, message = SavingsRules.TERM_MESSAGE)
        @Max(value = 120, message = SavingsRules.TERM_MESSAGE)
        @Digits(integer = 3, fraction = 0, message = SavingsRules.TERM_MESSAGE)
        BigDecimal termMonths,

        @NotNull(message = "Start date is required")
        @DateBetween(max = "2100-12-31", message = "Start date must be from 1900-01-01 to 2100-12-31")
        @JsonFormat(lenient = OptBoolean.FALSE)
        LocalDate startDate,

        @NotNull(message = "Interest payout is required")
        @Pattern(regexp = SavingsRules.PAYOUTS, message = SavingsRules.PAYOUTS_MESSAGE)
        String interestPayout,

        @Size(max = 1000, message = "Note must be at most 1000 characters")
        @Pattern(regexp = SavingsRules.TEXT, message = SavingsRules.TEXT_MESSAGE)
        String note
) {
    public BankDepositRequest {
        bankName = SavingsRules.clean(bankName);
        accountLast4 = SavingsRules.clean(accountLast4);
        note = SavingsRules.clean(note);
    }
}
