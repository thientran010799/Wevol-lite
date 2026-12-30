package com.wevol.savings.dto;

import com.wevol.savings.entity.GoldType;

import java.math.BigDecimal;
import java.time.Instant;

/** Price and time are null when the price was never set. */
public record GoldPriceResponse(GoldType goldType, BigDecimal pricePerChi, Instant updatedAt) {}
