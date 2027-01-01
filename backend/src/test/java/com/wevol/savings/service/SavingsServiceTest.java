package com.wevol.savings.service;

import com.wevol.config.AppConstants;
import com.wevol.config.ClockConfig;
import com.wevol.exception.AppException;
import com.wevol.savings.dto.SellGoldRequest;
import com.wevol.savings.dto.UpdateGoldHoldingRequest;
import com.wevol.savings.entity.GoldHolding;
import com.wevol.savings.entity.GoldType;
import com.wevol.savings.repository.BankDepositRepository;
import com.wevol.savings.repository.GoldHoldingRepository;
import com.wevol.savings.repository.GoldPriceRepository;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SavingsServiceTest {

    private static final UUID ID = UUID.randomUUID();
    private static final long VERSION = 3;
    private static final LocalDate BUY_DATE = LocalDate.of(2026, 5, 1);
    private static final LocalDate SELL_DATE = LocalDate.of(2026, 6, 1);
    private static final BigDecimal BUY_PRICE = new BigDecimal("8000000");
    private static final BigDecimal SELL_PRICE = new BigDecimal("9000000");

    private final GoldHoldingRepository gold = mock(GoldHoldingRepository.class);
    private final SavingsService service = serviceAt(Instant.parse("2026-12-31T03:00:00Z"));

    // --- Today ---

    @ParameterizedTest
    @CsvSource({"2026-12-30T16:59:59Z,2026-12-30", "2026-12-30T17:00:00Z,2026-12-31",
            "2026-12-30T17:30:00Z,2026-12-31"})
    void todayIsTheDateInVietnam(Instant now, LocalDate expected) {
        assertThat(serviceAt(now).getOverview().today()).isEqualTo(expected);
    }

    @Test
    void clockBeanUsesTheVietnamZone() {
        assertThat(new ClockConfig().clock().getZone().getId()).isEqualTo("Asia/Ho_Chi_Minh");
    }

    // --- Gold: edit and sell ---

    @Test
    void editWithAStaleVersionIsAConflictAndSavesNothing() {
        GoldHolding holding = stored("5");
        assertConflict(() -> service.updateGold(ID, edit(VERSION - 1)));
        assertHeld(holding, "5");
        assertNothingSaved();
    }

    @Test
    void editWithTheCurrentVersionIsSaved() {
        GoldHolding holding = stored("5");
        service.updateGold(ID, edit(VERSION));
        assertHeld(holding, "7");
        assertThat(saved()).containsExactly(holding);
    }

    @Test
    void saleWithAStaleVersionIsAConflictAndSavesNothing() {
        GoldHolding holding = stored("5");
        assertConflict(() -> service.sellGold(ID, sale("2", VERSION - 1)));
        assertHeld(holding, "5");
        assertNothingSaved();
    }

    @Test
    void partialSaleReducesTheOriginalAndAddsASoldRow() {
        GoldHolding holding = stored("5");
        service.sellGold(ID, sale("2", VERSION));

        assertHeld(holding, "3");
        List<GoldHolding> added = saved().stream().filter(h -> h != holding).toList();
        assertThat(added).singleElement().satisfies(sold -> {
            assertThat(sold.getId()).isNull();
            assertThat(sold.getCoupleId()).isEqualTo(AppConstants.COUPLE_ID);
            assertThat(sold.getQuantityChi()).isEqualByComparingTo("2");
            assertThat(sold.getSellDate()).isEqualTo(SELL_DATE);
            assertThat(sold.getSellPricePerChi()).isEqualTo(SELL_PRICE);
            assertThat(sold.getGoldType()).isEqualTo(GoldType.RING_9999);
            assertThat(sold.getBuyPricePerChi()).isEqualTo(BUY_PRICE);
            assertThat(sold.getBuyDate()).isEqualTo(BUY_DATE);
            assertThat(sold.getShop()).isEqualTo("Shop");
            assertThat(sold.getNote()).isEqualTo("Note");
        });
    }

    // 5.00 against 5 also covers equal quantities written with different decimals.
    @Test
    void fullSaleKeepsTheSameRow() {
        GoldHolding holding = stored("5.00");
        service.sellGold(ID, sale("5", VERSION));

        assertThat(holding.getQuantityChi()).isEqualByComparingTo("5");
        assertThat(holding.getSellDate()).isEqualTo(SELL_DATE);
        assertThat(holding.getSellPricePerChi()).isEqualTo(SELL_PRICE);
        assertThat(saved()).containsExactly(holding);
    }

    @Test
    void sellingASoldHoldingIsAConflict() {
        GoldHolding holding = storedSold("5");
        SellGoldRequest again = new SellGoldRequest(new BigDecimal("2"), SELL_DATE.plusDays(1),
                BigDecimal.ONE, BigDecimal.valueOf(VERSION));
        assertConflict(() -> service.sellGold(ID, again));
        assertThat(holding.getQuantityChi()).isEqualByComparingTo("5");
        assertThat(holding.getSellDate()).isEqualTo(SELL_DATE);
        assertThat(holding.getSellPricePerChi()).isEqualTo(SELL_PRICE);
        assertNothingSaved();
    }

    // --- Gold: revert ---

    @Test
    void revertClearsTheSaleOnly() {
        GoldHolding holding = storedSold("2");
        service.revertGoldSale(ID);
        assertHeld(holding, "2");
        assertThat(holding.getBuyPricePerChi()).isEqualTo(BUY_PRICE);
        assertThat(saved()).containsExactly(holding);
    }

    @Test
    void revertingAHeldHoldingIsAConflict() {
        GoldHolding holding = stored("5");
        assertConflict(() -> service.revertGoldSale(ID));
        assertHeld(holding, "5");
        assertNothingSaved();
    }

    // --- Fixtures ---

    private SavingsService serviceAt(Instant now) {
        return new SavingsService(gold, mock(GoldPriceRepository.class), mock(BankDepositRepository.class),
                Clock.fixed(now, ClockConfig.ZONE));
    }

    private GoldHolding stored(String quantity) {
        GoldHolding holding = new GoldHolding();
        ReflectionTestUtils.setField(holding, "id", ID);
        ReflectionTestUtils.setField(holding, "version", VERSION);
        holding.setCoupleId(AppConstants.COUPLE_ID);
        holding.setGoldType(GoldType.RING_9999);
        holding.setQuantityChi(new BigDecimal(quantity));
        holding.setBuyPricePerChi(BUY_PRICE);
        holding.setBuyDate(BUY_DATE);
        holding.setShop("Shop");
        holding.setNote("Note");
        when(gold.findByIdAndCoupleId(ID, AppConstants.COUPLE_ID)).thenReturn(Optional.of(holding));
        return holding;
    }

    private GoldHolding storedSold(String quantity) {
        GoldHolding holding = stored(quantity);
        holding.setSellDate(SELL_DATE);
        holding.setSellPricePerChi(SELL_PRICE);
        return holding;
    }

    private static UpdateGoldHoldingRequest edit(long version) {
        return new UpdateGoldHoldingRequest("SJC_BAR", new BigDecimal("7"), BUY_PRICE, BUY_DATE,
                null, null, BigDecimal.valueOf(version));
    }

    private static SellGoldRequest sale(String quantity, long version) {
        return new SellGoldRequest(new BigDecimal(quantity), SELL_DATE, SELL_PRICE, BigDecimal.valueOf(version));
    }

    private static void assertConflict(ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(AppException.class,
                ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    private static void assertHeld(GoldHolding holding, String quantity) {
        assertThat(holding.getQuantityChi()).isEqualByComparingTo(quantity);
        assertThat(holding.getSellDate()).isNull();
        assertThat(holding.getSellPricePerChi()).isNull();
    }

    /** Every distinct row handed to the repository, by either save method. */
    private List<GoldHolding> saved() {
        ArgumentCaptor<GoldHolding> flushed = ArgumentCaptor.forClass(GoldHolding.class);
        verify(gold, atLeastOnce()).saveAndFlush(flushed.capture());
        ArgumentCaptor<GoldHolding> plain = ArgumentCaptor.forClass(GoldHolding.class);
        verify(gold, atLeast(0)).save(plain.capture());
        return Stream.concat(plain.getAllValues().stream(), flushed.getAllValues().stream())
                .distinct().toList();
    }

    private void assertNothingSaved() {
        verify(gold, never()).save(any());
        verify(gold, never()).saveAndFlush(any());
    }
}
