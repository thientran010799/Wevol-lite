package com.wevol.savings.service;

import com.wevol.savings.dto.BankDepositResponse;
import com.wevol.savings.dto.GoldHoldingResponse;
import com.wevol.savings.dto.GoldPriceResponse;
import com.wevol.savings.dto.SavingsOverviewResponse;
import com.wevol.savings.dto.SavingsSummaryResponse;
import com.wevol.savings.entity.BankDeposit;
import com.wevol.savings.entity.GoldHolding;
import com.wevol.savings.entity.GoldPrice;
import com.wevol.savings.entity.GoldType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Amounts, statuses and date rules. Pure functions: the caller supplies today's date in Vietnam. */
public final class SavingsCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal RATE_DIVISOR = BigDecimal.valueOf(1200); // percent x months
    private static final int MATURING_SOON_DAYS = 30;

    private static final Comparator<GoldHolding> GOLD_ORDER = Comparator
            .comparing(GoldHolding::isSold)
            .thenComparing(h -> h.isSold() ? h.getSellDate() : h.getBuyDate(), Comparator.reverseOrder())
            .thenComparing(GoldHolding::getCreatedAt, Comparator.reverseOrder())
            .thenComparing(GoldHolding::getId);

    private static final Comparator<BankDeposit> OPEN_DEPOSIT_ORDER =
            Comparator.comparing(SavingsCalculator::maturityDate);
    private static final Comparator<BankDeposit> WITHDRAWN_DEPOSIT_ORDER =
            Comparator.comparing(BankDeposit::getWithdrawnDate, Comparator.reverseOrder());
    private static final Comparator<BankDeposit> DEPOSIT_ORDER = Comparator
            .comparing(BankDeposit::isWithdrawn)
            .thenComparing((a, b) -> (a.isWithdrawn() ? WITHDRAWN_DEPOSIT_ORDER : OPEN_DEPOSIT_ORDER).compare(a, b))
            .thenComparing(BankDeposit::getCreatedAt, Comparator.reverseOrder())
            .thenComparing(BankDeposit::getId);

    private SavingsCalculator() {}

    // --- Overview ---

    public static SavingsOverviewResponse overview(LocalDate today, List<GoldHolding> holdings,
                                                   List<GoldPrice> prices, List<BankDeposit> deposits) {
        Map<GoldType, GoldPrice> priceByType = new EnumMap<>(GoldType.class);
        prices.forEach(price -> priceByType.put(price.getGoldType(), price));

        List<GoldPriceResponse> priceResponses = Arrays.stream(GoldType.values())
                .map(type -> {
                    GoldPrice price = priceByType.get(type);
                    return price == null
                            ? new GoldPriceResponse(type, null, null)
                            : new GoldPriceResponse(type, dong(price.getPricePerChi()), price.getUpdatedAt());
                })
                .toList();
        List<GoldHoldingResponse> goldResponses = holdings.stream().sorted(GOLD_ORDER)
                .map(holding -> {
                    GoldPrice price = priceByType.get(holding.getGoldType());
                    return goldHolding(holding, price == null ? null : price.getPricePerChi());
                })
                .toList();
        List<BankDepositResponse> depositResponses = deposits.stream().sorted(DEPOSIT_ORDER)
                .map(deposit -> deposit(deposit, today))
                .toList();
        return new SavingsOverviewResponse(today, summary(goldResponses, depositResponses),
                priceResponses, goldResponses, depositResponses);
    }

    /** Adds up the rounded item amounts, so the summary always matches the lists. */
    static SavingsSummaryResponse summary(List<GoldHoldingResponse> holdings, List<BankDepositResponse> deposits) {
        List<GoldHoldingResponse> held = holdings.stream()
                .filter(h -> h.status() == GoldHoldingResponse.Status.HELD).toList();
        List<BankDepositResponse> open = deposits.stream()
                .filter(d -> d.status() != BankDepositResponse.Status.WITHDRAWN).toList();

        BigDecimal goldValue = sum(held, h -> h.currentValue() != null ? h.currentValue() : h.totalCost());
        BigDecimal bankPrincipal = sum(open, BankDepositResponse::principal);
        BigDecimal total = goldValue.add(bankPrincipal);
        BigDecimal goldPercent = percent(BigDecimal.ZERO);
        BigDecimal bankPercent = percent(BigDecimal.ZERO);
        if (total.signum() > 0) {
            goldPercent = goldValue.multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP);
            bankPercent = percent(HUNDRED.subtract(goldPercent));
        }
        return new SavingsSummaryResponse(total, goldValue, goldPercent, bankPrincipal, bankPercent,
                sum(held, h -> h.unrealizedProfit() != null ? h.unrealizedProfit() : BigDecimal.ZERO),
                sum(open, BankDepositResponse::expectedInterest));
    }

    // --- Gold ---

    static GoldHoldingResponse goldHolding(GoldHolding holding, BigDecimal currentPrice) {
        boolean sold = holding.isSold();
        BigDecimal quantity = holding.getQuantityChi();
        BigDecimal exactCost = quantity.multiply(holding.getBuyPricePerChi());
        BigDecimal totalCost = dong(exactCost);

        BigDecimal price = null;
        BigDecimal value = null;
        BigDecimal profit = null;
        BigDecimal profitPercent = null;
        if (!sold && currentPrice != null) {
            price = dong(currentPrice);
            value = dong(quantity.multiply(currentPrice));
            profit = value.subtract(totalCost);
            // Divides by the exact cost: the rounded cost of a tiny holding can be 0.
            profitPercent = profit.multiply(HUNDRED).divide(exactCost, 2, RoundingMode.HALF_UP);
        }
        BigDecimal realizedProfit = sold
                ? dong(quantity.multiply(holding.getSellPricePerChi().subtract(holding.getBuyPricePerChi())))
                : null;
        return new GoldHoldingResponse(holding.getId(), holding.getVersion(),
                sold ? GoldHoldingResponse.Status.SOLD : GoldHoldingResponse.Status.HELD,
                holding.getGoldType(), quantity.setScale(2, RoundingMode.HALF_UP),
                dong(holding.getBuyPricePerChi()), holding.getBuyDate(), holding.getShop(), holding.getNote(),
                totalCost, price, value, profit, profitPercent,
                holding.getSellDate(), sold ? dong(holding.getSellPricePerChi()) : null, realizedProfit);
    }

    /** @param sellDate the existing sell date, or null when the holding is not sold */
    static Map<String, String> buyDateErrors(LocalDate buyDate, LocalDate sellDate, LocalDate today) {
        if (buyDate.isAfter(today)) {
            return Map.of("buyDate", "Buy date cannot be in the future");
        }
        if (sellDate != null && buyDate.isAfter(sellDate)) {
            return Map.of("buyDate", "Buy date cannot be after the sell date");
        }
        return Map.of();
    }

    static Map<String, String> sellErrors(GoldHolding holding, BigDecimal quantity, LocalDate sellDate,
                                          LocalDate today) {
        Map<String, String> errors = new HashMap<>();
        if (quantity.compareTo(holding.getQuantityChi()) > 0) {
            errors.put("quantityChi", "Cannot sell more than is held");
        }
        if (sellDate.isAfter(today)) {
            errors.put("sellDate", "Sell date cannot be in the future");
        } else if (sellDate.isBefore(holding.getBuyDate())) {
            errors.put("sellDate", "Sell date cannot be before the buy date");
        }
        return errors;
    }

    // --- Bank deposits ---

    static LocalDate maturityDate(BankDeposit deposit) {
        return deposit.getStartDate().plusMonths(deposit.getTermMonths());
    }

    static BankDepositResponse deposit(BankDeposit deposit, LocalDate today) {
        LocalDate maturityDate = maturityDate(deposit);
        BankDepositResponse.Status status;
        if (deposit.isWithdrawn()) {
            status = BankDepositResponse.Status.WITHDRAWN;
        } else if (today.isBefore(maturityDate)) {
            status = BankDepositResponse.Status.ACTIVE;
        } else {
            status = BankDepositResponse.Status.MATURED;
        }
        Integer daysLeft = status == BankDepositResponse.Status.ACTIVE
                ? Math.toIntExact(ChronoUnit.DAYS.between(today, maturityDate)) : null;

        BigDecimal principal = dong(deposit.getPrincipal());
        BigDecimal interest = principal.multiply(deposit.getAnnualRate())
                .multiply(BigDecimal.valueOf(deposit.getTermMonths()))
                .divide(RATE_DIVISOR, 0, RoundingMode.HALF_UP);
        return new BankDepositResponse(deposit.getId(), status, deposit.getBankName(), deposit.getAccountLast4(),
                principal, percent(deposit.getAnnualRate()), deposit.getTermMonths(), deposit.getStartDate(),
                deposit.getInterestPayout(), deposit.getNote(),
                maturityDate, interest, principal.add(interest),
                daysLeft, daysLeft != null && daysLeft <= MATURING_SOON_DAYS,
                deposit.getWithdrawnDate(),
                deposit.isWithdrawn() ? dong(deposit.getWithdrawnAmount()) : null);
    }

    /** @param withdrawnDate the existing withdrawal date, or null when the deposit is not withdrawn */
    static Map<String, String> startDateErrors(LocalDate startDate, LocalDate withdrawnDate) {
        return withdrawnDate != null && startDate.isAfter(withdrawnDate)
                ? Map.of("startDate", "Start date cannot be after the withdrawal date")
                : Map.of();
    }

    static Map<String, String> withdrawErrors(BankDeposit deposit, LocalDate withdrawnDate, LocalDate today) {
        if (withdrawnDate.isAfter(today)) {
            return Map.of("withdrawnDate", "Withdrawal date cannot be in the future");
        }
        if (withdrawnDate.isBefore(deposit.getStartDate())) {
            return Map.of("withdrawnDate", "Withdrawal date cannot be before the start date");
        }
        return Map.of();
    }

    // --- Rounding ---

    private static BigDecimal dong(BigDecimal amount) {
        return amount.setScale(0, RoundingMode.HALF_UP);
    }

    private static BigDecimal percent(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static <T> BigDecimal sum(List<T> items, Function<T, BigDecimal> amount) {
        return items.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
