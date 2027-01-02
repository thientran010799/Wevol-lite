package com.wevol.savings.service;

import com.wevol.savings.dto.BankDepositResponse;
import com.wevol.savings.dto.GoldHoldingResponse;
import com.wevol.savings.dto.SavingsOverviewResponse;
import com.wevol.savings.dto.SavingsSummaryResponse;
import com.wevol.savings.entity.BankDeposit;
import com.wevol.savings.entity.GoldHolding;
import com.wevol.savings.entity.GoldPrice;
import com.wevol.savings.entity.GoldType;
import com.wevol.savings.entity.InterestPayout;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static com.wevol.savings.dto.BankDepositResponse.Status.*;
import static org.assertj.core.api.Assertions.assertThat;

class SavingsCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 31);
    private static final Instant CREATED = Instant.parse("2026-01-01T00:00:00Z");

    // --- Gold ---

    @Test
    void totalCostIsQuantityTimesBuyPrice() {
        assertThat(SavingsCalculator.goldHolding(held("20", "8000000"), null).totalCost())
                .isEqualTo(new BigDecimal("160000000"));
    }

    @Test
    void heldGoldShowsCurrentValueAndProfit() {
        GoldHoldingResponse r = SavingsCalculator.goldHolding(held("5", "8000000"), new BigDecimal("8400000"));
        assertThat(r.status()).isEqualTo(GoldHoldingResponse.Status.HELD);
        assertThat(r.currentPricePerChi()).isEqualTo(new BigDecimal("8400000"));
        assertThat(r.currentValue()).isEqualTo(new BigDecimal("42000000"));
        assertThat(r.unrealizedProfit()).isEqualTo(new BigDecimal("2000000"));
        assertThat(r.unrealizedProfitPercent()).isEqualTo(new BigDecimal("5.00"));
        assertThat(r.realizedProfit()).isNull();
    }

    @Test
    void heldGoldWithoutPriceHasNoCurrentValue() {
        GoldHoldingResponse r = SavingsCalculator.goldHolding(held("5", "8000000"), null);
        assertThat(r.currentPricePerChi()).isNull();
        assertThat(r.currentValue()).isNull();
        assertThat(r.unrealizedProfit()).isNull();
        assertThat(r.unrealizedProfitPercent()).isNull();
    }

    @Test
    void profitPercentWorksWhenTheCostRoundsToZero() {
        GoldHoldingResponse r = SavingsCalculator.goldHolding(held("0.01", "1"), new BigDecimal("100"));
        assertThat(r.totalCost()).isEqualTo(new BigDecimal("0"));
        assertThat(r.unrealizedProfitPercent()).isEqualTo(new BigDecimal("10000.00"));
    }

    @Test
    void amountsRoundHalfUp() {
        // 0.05 x 10 = 0.5 and 0.01 x 49 = 0.49
        assertThat(SavingsCalculator.goldHolding(held("0.05", "10"), null).totalCost()).isEqualTo(BigDecimal.ONE);
        assertThat(SavingsCalculator.goldHolding(held("0.01", "49"), null).totalCost()).isEqualTo(new BigDecimal("0"));
    }

    @Test
    void soldGoldShowsRealizedProfitOnly() {
        GoldHoldingResponse r = SavingsCalculator.goldHolding(
                sold("2", "8000000", "9000000"), new BigDecimal("8400000"));
        assertThat(r.status()).isEqualTo(GoldHoldingResponse.Status.SOLD);
        assertThat(r.realizedProfit()).isEqualTo(new BigDecimal("2000000"));
        assertThat(r.currentPricePerChi()).isNull();
        assertThat(r.currentValue()).isNull();
        assertThat(r.unrealizedProfit()).isNull();
    }

    @Test
    void amountsSentWithAnExponentComeBackPlain() {
        GoldHoldingResponse r = SavingsCalculator.goldHolding(held("5", "8E+6"), null);
        assertThat(r.buyPricePerChi().toString()).isEqualTo("8000000");
        assertThat(r.quantityChi().toString()).isEqualTo("5.00");
    }

    @Test
    void sellRules() {
        GoldHolding holding = held("5", "8000000");
        LocalDate buyDate = holding.getBuyDate();
        assertThat(SavingsCalculator.sellErrors(holding, new BigDecimal("5.00"), buyDate, TODAY)).isEmpty();
        assertThat(SavingsCalculator.sellErrors(holding, BigDecimal.ONE, TODAY, TODAY)).isEmpty();
        assertThat(SavingsCalculator.sellErrors(holding, new BigDecimal("5.01"), TODAY, TODAY))
                .containsOnlyKeys("quantityChi");
        assertThat(SavingsCalculator.sellErrors(holding, BigDecimal.ONE, buyDate.minusDays(1), TODAY))
                .containsOnlyKeys("sellDate");
        assertThat(SavingsCalculator.sellErrors(holding, BigDecimal.TEN, TODAY.plusDays(1), TODAY))
                .containsOnlyKeys("sellDate", "quantityChi");
    }

    @Test
    void buyDateRules() {
        assertThat(SavingsCalculator.buyDateErrors(TODAY, null, TODAY)).isEmpty();
        assertThat(SavingsCalculator.buyDateErrors(TODAY.plusDays(1), null, TODAY)).containsOnlyKeys("buyDate");
        assertThat(SavingsCalculator.buyDateErrors(TODAY, TODAY.minusDays(1), TODAY)).containsOnlyKeys("buyDate");
        assertThat(SavingsCalculator.buyDateErrors(TODAY, TODAY, TODAY)).isEmpty();
    }

    // --- Bank deposits ---

    @ParameterizedTest
    @EnumSource(InterestPayout.class)
    void depositAmountsDoNotDependOnPayout(InterestPayout payout) {
        BankDeposit deposit = deposit("100000000", "6", 6, LocalDate.of(2026, 8, 31));
        deposit.setInterestPayout(payout);
        BankDepositResponse r = SavingsCalculator.deposit(deposit, TODAY);
        assertThat(r.maturityDate()).isEqualTo(LocalDate.of(2027, 2, 28));
        assertThat(r.expectedInterest()).isEqualTo(new BigDecimal("3000000"));
        assertThat(r.expectedTotal()).isEqualTo(new BigDecimal("103000000"));
        assertThat(r.daysUntilMaturity()).isEqualTo(59);
        assertThat(r.annualRate()).isEqualTo(new BigDecimal("6.00"));
    }

    @ParameterizedTest
    @CsvSource({"2026-01-31,1,2026-02-28", "2028-01-31,1,2028-02-29", "2026-01-31,2,2026-03-31",
            "2024-02-29,12,2025-02-28", "2026-05-15,120,2036-05-15"})
    void maturityUsesCalendarMonths(LocalDate start, int term, LocalDate expected) {
        assertThat(SavingsCalculator.maturityDate(deposit("1", "1", term, start))).isEqualTo(expected);
    }

    @Test
    void interestIsRoundedOnce() {
        // 1,000,000 x 5.55 x 7 / 1200 = 32,375; 1,000,001 gives 32,375.03; 100 x 6 x 1 / 1200 = 0.5
        assertThat(interest("1000000", "5.55", 7)).isEqualTo(new BigDecimal("32375"));
        assertThat(interest("1000001", "5.55", 7)).isEqualTo(new BigDecimal("32375"));
        assertThat(interest("100", "6", 1)).isEqualTo(BigDecimal.ONE);
    }

    @ParameterizedTest
    @CsvSource({"-1,MATURED,,false", "0,MATURED,,false", "1,ACTIVE,1,true",
            "30,ACTIVE,30,true", "31,ACTIVE,31,false"})
    void statusAndMaturingSoonFollowTheMaturityDate(int daysLeft, BankDepositResponse.Status status,
                                                    Integer daysUntilMaturity, boolean soon) {
        BankDeposit deposit = deposit("1000", "6", 6, LocalDate.of(2026, 6, 15));
        BankDepositResponse r = SavingsCalculator.deposit(deposit, LocalDate.of(2026, 12, 15).minusDays(daysLeft));
        assertThat(r.status()).isEqualTo(status);
        assertThat(r.daysUntilMaturity()).isEqualTo(daysUntilMaturity);
        assertThat(r.maturingSoon()).isEqualTo(soon);
    }

    @Test
    void withdrawnDepositIsNeverMaturingSoon() {
        BankDeposit deposit = deposit("1000", "6", 1, TODAY.minusDays(5));
        deposit.setWithdrawnDate(TODAY);
        deposit.setWithdrawnAmount(BigDecimal.ZERO);
        BankDepositResponse r = SavingsCalculator.deposit(deposit, TODAY);
        assertThat(r.status()).isEqualTo(WITHDRAWN);
        assertThat(r.daysUntilMaturity()).isNull();
        assertThat(r.maturingSoon()).isFalse();
        assertThat(r.withdrawnAmount()).isEqualTo(BigDecimal.ZERO);
    }

    @Test
    void withdrawalDateRules() {
        LocalDate start = TODAY.minusDays(10);
        BankDeposit deposit = deposit("1000", "6", 6, start);
        assertThat(SavingsCalculator.withdrawErrors(deposit, start, TODAY)).isEmpty();
        assertThat(SavingsCalculator.withdrawErrors(deposit, TODAY, TODAY)).isEmpty();
        assertThat(SavingsCalculator.withdrawErrors(deposit, start.minusDays(1), TODAY))
                .containsOnlyKeys("withdrawnDate");
        assertThat(SavingsCalculator.withdrawErrors(deposit, TODAY.plusDays(1), TODAY))
                .containsOnlyKeys("withdrawnDate");
        assertThat(SavingsCalculator.startDateErrors(TODAY, null)).isEmpty();
        assertThat(SavingsCalculator.startDateErrors(TODAY, TODAY)).isEmpty();
        assertThat(SavingsCalculator.startDateErrors(TODAY.plusDays(1), TODAY)).containsOnlyKeys("startDate");
    }

    // --- Overview ---

    @Test
    void emptyOverviewIsAllZeros() {
        SavingsOverviewResponse r = SavingsCalculator.overview(TODAY, List.of(), List.of(), List.of());
        assertSummary(r.summary(), "0", "0", "0", "0", "0", "0", "0");
        assertThat(r.goldPrices()).extracting("goldType").containsExactly(
                GoldType.SJC_BAR, GoldType.RING_9999, GoldType.GOLD_24K,
                GoldType.GOLD_23K, GoldType.GOLD_18K, GoldType.OTHER);
        assertThat(r.goldPrices()).allMatch(p -> p.pricePerChi() == null && p.updatedAt() == null);
        assertThat(r.goldHoldings()).isEmpty();
        assertThat(r.deposits()).isEmpty();
    }

    @Test
    void summaryCountsOnlyHeldGoldAndOpenDeposits() {
        GoldHolding priced = held("5", "8000000");
        GoldHolding unpriced = held("1", "8000000");
        unpriced.setGoldType(GoldType.OTHER);
        BankDeposit open = deposit("50000000", "6", 12, LocalDate.of(2026, 6, 1));
        BankDeposit withdrawn = deposit("70000000", "6", 12, LocalDate.of(2026, 6, 1));
        withdrawn.setWithdrawnDate(TODAY);
        withdrawn.setWithdrawnAmount(new BigDecimal("70000001"));
        List<GoldPrice> prices = List.of(
                new GoldPrice(UUID.randomUUID(), GoldType.SJC_BAR, new BigDecimal("8400000"), CREATED));

        SavingsSummaryResponse before = SavingsCalculator.overview(TODAY,
                List.of(priced, unpriced), prices, List.of(open)).summary();
        assertSummary(before, "100000000", "50000000", "50", "50000000", "50", "2000000", "3000000");

        SavingsSummaryResponse after = SavingsCalculator.overview(TODAY,
                List.of(priced, unpriced, sold("9", "8000000", "9000000")), prices,
                List.of(open, withdrawn)).summary();
        assertThat(after).isEqualTo(before);
    }

    @Test
    void goldPriceAffectsOnlyItsOwnTypeAndTheSummary() {
        GoldHolding gold23k = held("2", "7000000");
        gold23k.setGoldType(GoldType.GOLD_23K);
        GoldHolding gold24k = held("1", "8000000");
        gold24k.setGoldType(GoldType.GOLD_24K);
        GoldHolding other = held("1", "5000000");
        other.setGoldType(GoldType.OTHER);
        List<GoldHolding> holdings = List.of(gold23k, gold24k, other);
        GoldPrice price24k = new GoldPrice(UUID.randomUUID(), GoldType.GOLD_24K, new BigDecimal("8400000"), CREATED);
        GoldPrice priceOther = new GoldPrice(UUID.randomUUID(), GoldType.OTHER, new BigDecimal("5500000"), CREATED);
        GoldPrice price23k = new GoldPrice(UUID.randomUUID(), GoldType.GOLD_23K, new BigDecimal("7500000"), CREATED);

        SavingsOverviewResponse before = SavingsCalculator.overview(TODAY, holdings,
                List.of(price24k, priceOther), List.of());
        GoldHoldingResponse unpriced = holding(before, gold23k);
        assertThat(unpriced.currentPricePerChi()).isNull();
        assertThat(unpriced.currentValue()).isNull();
        assertThat(unpriced.unrealizedProfit()).isNull();
        // 23K counts at its cost of 14,000,000.
        assertSummary(before.summary(), "27900000", "27900000", "100", "0", "0", "900000", "0");

        SavingsOverviewResponse after = SavingsCalculator.overview(TODAY, holdings,
                List.of(price24k, priceOther, price23k), List.of());
        GoldHoldingResponse priced = holding(after, gold23k);
        assertThat(priced.currentValue()).isEqualTo(new BigDecimal("15000000"));
        assertThat(priced.unrealizedProfit()).isEqualTo(new BigDecimal("1000000"));
        assertSummary(after.summary(), "28900000", "28900000", "100", "0", "0", "1900000", "0");

        assertThat(holding(after, gold24k)).isEqualTo(holding(before, gold24k));
        assertThat(holding(after, other)).isEqualTo(holding(before, other));
    }

    @Test
    void percentagesAddUpToOneHundred() {
        SavingsSummaryResponse r = SavingsCalculator.overview(TODAY,
                List.of(held("5", "8400000")), List.of(),
                List.of(deposit("100000000", "6", 6, LocalDate.of(2026, 8, 31)))).summary();
        assertThat(r.goldPercent()).isEqualTo(new BigDecimal("29.58"));
        assertThat(r.bankPercent()).isEqualTo(new BigDecimal("70.42"));
    }

    @Test
    void maturedDepositsStayInTheSummary() {
        SavingsOverviewResponse r = SavingsCalculator.overview(TODAY, List.of(), List.of(),
                List.of(deposit("1000000", "6", 1, LocalDate.of(2026, 1, 1))));
        assertThat(r.deposits().get(0).status()).isEqualTo(MATURED);
        assertThat(r.summary().totalSavings()).isEqualTo(new BigDecimal("1000000"));
    }

    @Test
    void listsAreOrdered() {
        GoldHolding heldOld = at(held("1", "1"), LocalDate.of(2026, 1, 1), CREATED);
        GoldHolding heldNew = at(held("1", "1"), LocalDate.of(2026, 2, 1), CREATED);
        GoldHolding heldNewLater = at(held("1", "1"), LocalDate.of(2026, 2, 1), CREATED.plusSeconds(1));
        GoldHolding soldOld = sold("1", "1", "2");
        soldOld.setSellDate(LocalDate.of(2026, 5, 1));
        GoldHolding soldNew = sold("1", "1", "2");
        BankDeposit late = deposit("1", "1", 12, LocalDate.of(2026, 8, 1));
        BankDeposit near = deposit("1", "1", 1, LocalDate.of(2026, 12, 15));
        BankDeposit withdrawnOld = withdrawn(LocalDate.of(2026, 9, 1));
        BankDeposit withdrawnNew = withdrawn(LocalDate.of(2026, 10, 1));

        SavingsOverviewResponse r = SavingsCalculator.overview(TODAY,
                List.of(soldOld, heldOld, soldNew, heldNew, heldNewLater), List.of(),
                List.of(withdrawnOld, late, withdrawnNew, near));
        assertThat(r.goldHoldings()).extracting(GoldHoldingResponse::id).containsExactly(
                heldNewLater.getId(), heldNew.getId(), heldOld.getId(), soldNew.getId(), soldOld.getId());
        assertThat(r.deposits()).extracting(BankDepositResponse::id).containsExactly(
                near.getId(), late.getId(), withdrawnNew.getId(), withdrawnOld.getId());
    }

    // --- Fixtures ---

    private static void assertSummary(SavingsSummaryResponse s, String... expected) {
        assertThat(List.of(s.totalSavings(), s.goldValue(), s.goldPercent(), s.bankPrincipal(),
                s.bankPercent(), s.goldUnrealizedProfit(), s.expectedBankInterest()))
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(java.util.Arrays.stream(expected).map(BigDecimal::new).toArray(BigDecimal[]::new));
    }

    private static GoldHoldingResponse holding(SavingsOverviewResponse overview, GoldHolding holding) {
        return overview.goldHoldings().stream()
                .filter(h -> h.id().equals(holding.getId())).findFirst().orElseThrow();
    }

    private static BigDecimal interest(String principal, String rate, int term) {
        return SavingsCalculator.deposit(deposit(principal, rate, term, TODAY), TODAY).expectedInterest();
    }

    private static GoldHolding held(String quantity, String buyPrice) {
        GoldHolding holding = new GoldHolding();
        holding.setGoldType(GoldType.SJC_BAR);
        holding.setQuantityChi(new BigDecimal(quantity));
        holding.setBuyPricePerChi(new BigDecimal(buyPrice));
        return at(holding, LocalDate.of(2026, 5, 1), CREATED);
    }

    private static GoldHolding sold(String quantity, String buyPrice, String sellPrice) {
        GoldHolding holding = held(quantity, buyPrice);
        holding.setSellDate(LocalDate.of(2026, 6, 1));
        holding.setSellPricePerChi(new BigDecimal(sellPrice));
        return holding;
    }

    private static GoldHolding at(GoldHolding holding, LocalDate buyDate, Instant createdAt) {
        holding.setBuyDate(buyDate);
        ReflectionTestUtils.setField(holding, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(holding, "createdAt", createdAt);
        return holding;
    }

    private static BankDeposit deposit(String principal, String rate, int term, LocalDate start) {
        BankDeposit deposit = new BankDeposit();
        deposit.setBankName("ABC Bank");
        deposit.setPrincipal(new BigDecimal(principal));
        deposit.setAnnualRate(new BigDecimal(rate));
        deposit.setTermMonths(term);
        deposit.setStartDate(start);
        deposit.setInterestPayout(InterestPayout.AT_MATURITY);
        ReflectionTestUtils.setField(deposit, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(deposit, "createdAt", CREATED);
        return deposit;
    }

    private static BankDeposit withdrawn(LocalDate date) {
        BankDeposit deposit = deposit("1", "1", 1, LocalDate.of(2026, 1, 1));
        deposit.setWithdrawnDate(date);
        deposit.setWithdrawnAmount(BigDecimal.ONE);
        return deposit;
    }
}
