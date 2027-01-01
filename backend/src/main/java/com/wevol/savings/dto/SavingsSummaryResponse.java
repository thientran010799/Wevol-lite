package com.wevol.savings.dto;

import java.math.BigDecimal;

public record SavingsSummaryResponse(
        BigDecimal totalSavings,
        BigDecimal goldValue,
        BigDecimal goldPercent,
        BigDecimal bankPrincipal,
        BigDecimal bankPercent,
        BigDecimal goldUnrealizedProfit,
        BigDecimal expectedBankInterest
) {}
