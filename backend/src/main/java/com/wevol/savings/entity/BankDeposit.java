package com.wevol.savings.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "bank_deposits")
public class BankDeposit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "couple_id", nullable = false)
    private UUID coupleId;

    @Column(name = "bank_name", nullable = false)
    private String bankName;

    @Column(name = "account_last4", length = 4)
    private String accountLast4;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal principal;

    @Column(name = "annual_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal annualRate;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "term_months", nullable = false)
    private int termMonths;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "interest_payout", nullable = false, length = 20)
    private InterestPayout interestPayout;

    @Column(length = 1000)
    private String note;

    @Column(name = "withdrawn_date")
    private LocalDate withdrawnDate;

    @Column(name = "withdrawn_amount", precision = 14, scale = 0)
    private BigDecimal withdrawnAmount;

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

    public boolean isWithdrawn() { return withdrawnDate != null; }

    public UUID getId() { return id; }
    public UUID getCoupleId() { return coupleId; }
    public void setCoupleId(UUID coupleId) { this.coupleId = coupleId; }
    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }
    public String getAccountLast4() { return accountLast4; }
    public void setAccountLast4(String accountLast4) { this.accountLast4 = accountLast4; }
    public BigDecimal getPrincipal() { return principal; }
    public void setPrincipal(BigDecimal principal) { this.principal = principal; }
    public BigDecimal getAnnualRate() { return annualRate; }
    public void setAnnualRate(BigDecimal annualRate) { this.annualRate = annualRate; }
    public int getTermMonths() { return termMonths; }
    public void setTermMonths(int termMonths) { this.termMonths = termMonths; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public InterestPayout getInterestPayout() { return interestPayout; }
    public void setInterestPayout(InterestPayout interestPayout) { this.interestPayout = interestPayout; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public LocalDate getWithdrawnDate() { return withdrawnDate; }
    public void setWithdrawnDate(LocalDate withdrawnDate) { this.withdrawnDate = withdrawnDate; }
    public BigDecimal getWithdrawnAmount() { return withdrawnAmount; }
    public void setWithdrawnAmount(BigDecimal withdrawnAmount) { this.withdrawnAmount = withdrawnAmount; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
