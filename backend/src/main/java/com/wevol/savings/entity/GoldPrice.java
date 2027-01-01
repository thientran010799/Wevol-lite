package com.wevol.savings.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Read-only here: prices are written by GoldPriceRepository.upsert. */
@Entity
@Table(name = "gold_prices")
@IdClass(GoldPrice.Key.class)
public class GoldPrice {

    @Id
    @Column(name = "couple_id", nullable = false)
    private UUID coupleId;

    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "gold_type", nullable = false, length = 20)
    private GoldType goldType;

    @Column(name = "price_per_chi", nullable = false, precision = 10, scale = 0)
    private BigDecimal pricePerChi;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected GoldPrice() {}

    public GoldPrice(UUID coupleId, GoldType goldType, BigDecimal pricePerChi, Instant updatedAt) {
        this.coupleId = coupleId;
        this.goldType = goldType;
        this.pricePerChi = pricePerChi;
        this.updatedAt = updatedAt;
    }

    public UUID getCoupleId() { return coupleId; }
    public GoldType getGoldType() { return goldType; }
    public BigDecimal getPricePerChi() { return pricePerChi; }
    public Instant getUpdatedAt() { return updatedAt; }

    public static class Key implements Serializable {
        private UUID coupleId;
        private GoldType goldType;

        @Override
        public boolean equals(Object o) {
            return o instanceof Key other
                    && Objects.equals(coupleId, other.coupleId)
                    && goldType == other.goldType;
        }

        @Override
        public int hashCode() {
            return Objects.hash(coupleId, goldType);
        }
    }
}
