package com.wevol.savings.dto;

import com.wevol.savings.entity.GoldType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record GoldHoldingResponse(
        UUID id,
        long version,
        Status status,
        GoldType goldType,
        BigDecimal quantityChi,
        BigDecimal buyPricePerChi,
        LocalDate buyDate,
        String shop,
        String note,
        BigDecimal totalCost,
        // Null when sold, or when the type has no price.
        BigDecimal currentPricePerChi,
        BigDecimal currentValue,
        BigDecimal unrealizedProfit,
        BigDecimal unrealizedProfitPercent,
        // Null unless sold.
        LocalDate sellDate,
        BigDecimal sellPricePerChi,
        BigDecimal realizedProfit
) {
    public enum Status { HELD, SOLD }
}
