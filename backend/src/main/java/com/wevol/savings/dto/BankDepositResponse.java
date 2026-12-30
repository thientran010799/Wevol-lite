package com.wevol.savings.dto;

import com.wevol.savings.entity.InterestPayout;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record BankDepositResponse(
        UUID id,
        Status status,
        String bankName,
        String accountLast4,
        BigDecimal principal,
        BigDecimal annualRate,
        int termMonths,
        LocalDate startDate,
        InterestPayout interestPayout,
        String note,
        LocalDate maturityDate,
        BigDecimal expectedInterest,
        BigDecimal expectedTotal,
        // Null unless active.
        Integer daysUntilMaturity,
        boolean maturingSoon,
        // Null unless withdrawn.
        LocalDate withdrawnDate,
        BigDecimal withdrawnAmount
) {
    public enum Status { ACTIVE, MATURED, WITHDRAWN }
}
