package com.wevol.savings.dto;

import java.time.LocalDate;
import java.util.List;

/** Returned by every savings endpoint, so the page always replaces its data as a whole. */
public record SavingsOverviewResponse(
        LocalDate today,
        SavingsSummaryResponse summary,
        List<GoldPriceResponse> goldPrices,
        List<GoldHoldingResponse> goldHoldings,
        List<BankDepositResponse> deposits
) {}
