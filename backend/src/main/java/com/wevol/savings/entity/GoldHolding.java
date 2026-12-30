package com.wevol.savings.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "gold_holdings")
public class GoldHolding {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "couple_id", nullable = false)
    private UUID coupleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "gold_type", nullable = false, length = 20)
    private GoldType goldType;

    @Column(name = "quantity_chi", nullable = false, precision = 7, scale = 2)
    private BigDecimal quantityChi;

    @Column(name = "buy_price_per_chi", nullable = false, precision = 10, scale = 0)
    private BigDecimal buyPricePerChi;

    @Column(name = "buy_date", nullable = false)
    private LocalDate buyDate;

    private String shop;

    @Column(length = 1000)
    private String note;

    @Column(name = "sell_date")
    private LocalDate sellDate;

    @Column(name = "sell_price_per_chi", precision = 10, scale = 0)
    private BigDecimal sellPricePerChi;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public boolean isSold() { return sellDate != null; }

    public UUID getId() { return id; }
    public UUID getCoupleId() { return coupleId; }
    public void setCoupleId(UUID coupleId) { this.coupleId = coupleId; }
    public GoldType getGoldType() { return goldType; }
    public void setGoldType(GoldType goldType) { this.goldType = goldType; }
    public BigDecimal getQuantityChi() { return quantityChi; }
    public void setQuantityChi(BigDecimal quantityChi) { this.quantityChi = quantityChi; }
    public BigDecimal getBuyPricePerChi() { return buyPricePerChi; }
    public void setBuyPricePerChi(BigDecimal buyPricePerChi) { this.buyPricePerChi = buyPricePerChi; }
    public LocalDate getBuyDate() { return buyDate; }
    public void setBuyDate(LocalDate buyDate) { this.buyDate = buyDate; }
    public String getShop() { return shop; }
    public void setShop(String shop) { this.shop = shop; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public LocalDate getSellDate() { return sellDate; }
    public void setSellDate(LocalDate sellDate) { this.sellDate = sellDate; }
    public BigDecimal getSellPricePerChi() { return sellPricePerChi; }
    public void setSellPricePerChi(BigDecimal sellPricePerChi) { this.sellPricePerChi = sellPricePerChi; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
