package com.wevol.savings.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record WithdrawDepositRequest(
        @NotNull(message = "Withdrawal date is required")
        @DateBetween
        @JsonFormat(lenient = OptBoolean.FALSE)
        LocalDate withdrawnDate,

        @NotNull(message = "Withdrawn amount is required")
        @PositiveOrZero(message = SavingsRules.WITHDRAWN_MESSAGE)
        @DecimalMax(value = SavingsRules.MAX_WITHDRAWN, message = SavingsRules.WITHDRAWN_MESSAGE)
        @Digits(integer = 14, fraction = 0, message = SavingsRules.WITHDRAWN_MESSAGE)
        BigDecimal withdrawnAmount
) {}
