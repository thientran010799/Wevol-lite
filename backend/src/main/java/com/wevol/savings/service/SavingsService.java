package com.wevol.savings.service;

import com.wevol.config.AppConstants;
import com.wevol.exception.AppException;
import com.wevol.exception.FieldValidationException;
import com.wevol.savings.dto.*;
import com.wevol.savings.entity.BankDeposit;
import com.wevol.savings.entity.GoldHolding;
import com.wevol.savings.entity.GoldType;
import com.wevol.savings.entity.InterestPayout;
import com.wevol.savings.repository.BankDepositRepository;
import com.wevol.savings.repository.GoldHoldingRepository;
import com.wevol.savings.repository.GoldPriceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/** Every change returns the overview, read in the same transaction as the change. */
@Service
@Transactional
public class SavingsService {

    private final GoldHoldingRepository goldRepository;
    private final GoldPriceRepository priceRepository;
    private final BankDepositRepository depositRepository;
    private final Clock clock;

    public SavingsService(GoldHoldingRepository goldRepository,
                          GoldPriceRepository priceRepository,
                          BankDepositRepository depositRepository,
                          Clock clock) {
        this.goldRepository = goldRepository;
        this.priceRepository = priceRepository;
        this.depositRepository = depositRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public SavingsOverviewResponse getOverview() {
        return overview(today());
    }

    // --- Gold ---

    public SavingsOverviewResponse createGold(CreateGoldHoldingRequest request) {
        LocalDate today = today();
        reject(SavingsCalculator.buyDateErrors(request.buyDate(), null, today));
        GoldHolding holding = new GoldHolding();
        holding.setCoupleId(AppConstants.COUPLE_ID);
        applyGoldFields(holding, request.goldType(), request.quantityChi(), request.buyPricePerChi(),
                request.buyDate(), request.shop(), request.note());
        goldRepository.saveAndFlush(holding);
        return overview(today);
    }

    public SavingsOverviewResponse updateGold(UUID id, UpdateGoldHoldingRequest request) {
        LocalDate today = today();
        GoldHolding holding = requireGold(id);
        requireVersion(holding, request.version());
        reject(SavingsCalculator.buyDateErrors(request.buyDate(), holding.getSellDate(), today));
        applyGoldFields(holding, request.goldType(), request.quantityChi(), request.buyPricePerChi(),
                request.buyDate(), request.shop(), request.note());
        // Flush here so the overview carries the new version.
        goldRepository.saveAndFlush(holding);
        return overview(today);
    }

    public SavingsOverviewResponse deleteGold(UUID id) {
        goldRepository.delete(requireGold(id));
        goldRepository.flush();
        return overview(today());
    }

    public SavingsOverviewResponse sellGold(UUID id, SellGoldRequest request) {
        LocalDate today = today();
        GoldHolding holding = requireGold(id);
        requireVersion(holding, request.version());
        if (holding.isSold()) {
            throw new AppException(HttpStatus.CONFLICT, "This gold holding is already sold");
        }
        reject(SavingsCalculator.sellErrors(holding, request.quantityChi(), request.sellDate(), today));

        BigDecimal remaining = holding.getQuantityChi().subtract(request.quantityChi());
        GoldHolding sold = holding;
        if (remaining.signum() > 0) {
            holding.setQuantityChi(remaining);
            goldRepository.save(holding);
            sold = new GoldHolding();
            sold.setCoupleId(holding.getCoupleId());
            sold.setGoldType(holding.getGoldType());
            sold.setQuantityChi(request.quantityChi());
            sold.setBuyPricePerChi(holding.getBuyPricePerChi());
            sold.setBuyDate(holding.getBuyDate());
            sold.setShop(holding.getShop());
            sold.setNote(holding.getNote());
        }
        sold.setSellDate(request.sellDate());
        sold.setSellPricePerChi(request.sellPricePerChi());
        goldRepository.saveAndFlush(sold);
        return overview(today);
    }

    public SavingsOverviewResponse revertGoldSale(UUID id) {
        GoldHolding holding = requireGold(id);
        if (!holding.isSold()) {
            throw new AppException(HttpStatus.CONFLICT, "This gold holding is not sold");
        }
        holding.setSellDate(null);
        holding.setSellPricePerChi(null);
        goldRepository.saveAndFlush(holding);
        return overview(today());
    }

    public SavingsOverviewResponse updateGoldPrice(GoldType goldType, UpdateGoldPriceRequest request) {
        priceRepository.upsert(AppConstants.COUPLE_ID, goldType.name(), request.pricePerChi());
        return overview(today());
    }

    // --- Bank deposits ---

    public SavingsOverviewResponse createDeposit(BankDepositRequest request) {
        BankDeposit deposit = new BankDeposit();
        deposit.setCoupleId(AppConstants.COUPLE_ID);
        applyDepositFields(deposit, request);
        depositRepository.saveAndFlush(deposit);
        return overview(today());
    }

    public SavingsOverviewResponse updateDeposit(UUID id, BankDepositRequest request) {
        BankDeposit deposit = requireDeposit(id);
        reject(SavingsCalculator.startDateErrors(request.startDate(), deposit.getWithdrawnDate()));
        applyDepositFields(deposit, request);
        depositRepository.saveAndFlush(deposit);
        return overview(today());
    }

    public SavingsOverviewResponse deleteDeposit(UUID id) {
        depositRepository.delete(requireDeposit(id));
        depositRepository.flush();
        return overview(today());
    }

    public SavingsOverviewResponse withdrawDeposit(UUID id, WithdrawDepositRequest request) {
        LocalDate today = today();
        BankDeposit deposit = requireDeposit(id);
        if (deposit.isWithdrawn()) {
            throw new AppException(HttpStatus.CONFLICT, "This deposit is already withdrawn");
        }
        reject(SavingsCalculator.withdrawErrors(deposit, request.withdrawnDate(), today));
        deposit.setWithdrawnDate(request.withdrawnDate());
        deposit.setWithdrawnAmount(request.withdrawnAmount());
        depositRepository.saveAndFlush(deposit);
        return overview(today);
    }

    public SavingsOverviewResponse undoWithdrawDeposit(UUID id) {
        BankDeposit deposit = requireDeposit(id);
        if (!deposit.isWithdrawn()) {
            throw new AppException(HttpStatus.CONFLICT, "This deposit is not withdrawn");
        }
        deposit.setWithdrawnDate(null);
        deposit.setWithdrawnAmount(null);
        depositRepository.saveAndFlush(deposit);
        return overview(today());
    }

    // --- Helpers ---

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private SavingsOverviewResponse overview(LocalDate today) {
        return SavingsCalculator.overview(today,
                goldRepository.findByCoupleId(AppConstants.COUPLE_ID),
                priceRepository.findByCoupleId(AppConstants.COUPLE_ID),
                depositRepository.findByCoupleId(AppConstants.COUPLE_ID));
    }

    private GoldHolding requireGold(UUID id) {
        return goldRepository.findByIdAndCoupleId(id, AppConstants.COUPLE_ID)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Gold holding not found"));
    }

    private BankDeposit requireDeposit(UUID id) {
        return depositRepository.findByIdAndCoupleId(id, AppConstants.COUPLE_ID)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Deposit not found"));
    }

    // Catches a form opened before the last change. Two requests at the same moment both pass here;
    // the @Version check on flush then fails one of them with the same 409.
    private void requireVersion(GoldHolding holding, BigDecimal version) {
        if (version.compareTo(BigDecimal.valueOf(holding.getVersion())) != 0) {
            throw new AppException(HttpStatus.CONFLICT,
                    "This gold holding was changed since it was loaded. Reload and try again");
        }
    }

    private void reject(Map<String, String> errors) {
        if (!errors.isEmpty()) {
            throw new FieldValidationException(errors);
        }
    }

    private void applyGoldFields(GoldHolding holding, String goldType, BigDecimal quantityChi,
                                 BigDecimal buyPricePerChi, LocalDate buyDate, String shop, String note) {
        holding.setGoldType(GoldType.valueOf(goldType));
        holding.setQuantityChi(quantityChi);
        holding.setBuyPricePerChi(buyPricePerChi);
        holding.setBuyDate(buyDate);
        holding.setShop(shop);
        holding.setNote(note);
    }

    private void applyDepositFields(BankDeposit deposit, BankDepositRequest request) {
        deposit.setBankName(request.bankName());
        deposit.setAccountLast4(request.accountLast4());
        deposit.setPrincipal(request.principal());
        deposit.setAnnualRate(request.annualRate());
        deposit.setTermMonths(request.termMonths().intValueExact());
        deposit.setStartDate(request.startDate());
        deposit.setInterestPayout(InterestPayout.valueOf(request.interestPayout()));
        deposit.setNote(request.note());
    }
}
