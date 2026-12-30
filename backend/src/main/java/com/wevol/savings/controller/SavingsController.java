package com.wevol.savings.controller;

import com.wevol.savings.dto.*;
import com.wevol.savings.entity.GoldType;
import com.wevol.savings.service.SavingsService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/savings")
public class SavingsController {

    private final SavingsService savingsService;

    public SavingsController(SavingsService savingsService) {
        this.savingsService = savingsService;
    }

    @GetMapping
    public ResponseEntity<SavingsOverviewResponse> get() {
        return ResponseEntity.ok(savingsService.getOverview());
    }

    @PostMapping("/gold")
    public ResponseEntity<SavingsOverviewResponse> createGold(@Valid @RequestBody CreateGoldHoldingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(savingsService.createGold(request));
    }

    @PutMapping("/gold/{id}")
    public ResponseEntity<SavingsOverviewResponse> updateGold(@PathVariable UUID id,
                                                              @Valid @RequestBody UpdateGoldHoldingRequest request) {
        return ResponseEntity.ok(savingsService.updateGold(id, request));
    }

    @DeleteMapping("/gold/{id}")
    public ResponseEntity<SavingsOverviewResponse> deleteGold(@PathVariable UUID id) {
        return ResponseEntity.ok(savingsService.deleteGold(id));
    }

    @PostMapping("/gold/{id}/sell")
    public ResponseEntity<SavingsOverviewResponse> sellGold(@PathVariable UUID id,
                                                            @Valid @RequestBody SellGoldRequest request) {
        return ResponseEntity.ok(savingsService.sellGold(id, request));
    }

    @PostMapping("/gold/{id}/revert")
    public ResponseEntity<SavingsOverviewResponse> revertGoldSale(@PathVariable UUID id) {
        return ResponseEntity.ok(savingsService.revertGoldSale(id));
    }

    @PutMapping("/gold-prices/{goldType}")
    public ResponseEntity<SavingsOverviewResponse> updateGoldPrice(@PathVariable GoldType goldType,
                                                                   @Valid @RequestBody UpdateGoldPriceRequest request) {
        return ResponseEntity.ok(savingsService.updateGoldPrice(goldType, request));
    }

    @PostMapping("/deposits")
    public ResponseEntity<SavingsOverviewResponse> createDeposit(@Valid @RequestBody BankDepositRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(savingsService.createDeposit(request));
    }

    @PutMapping("/deposits/{id}")
    public ResponseEntity<SavingsOverviewResponse> updateDeposit(@PathVariable UUID id,
                                                                 @Valid @RequestBody BankDepositRequest request) {
        return ResponseEntity.ok(savingsService.updateDeposit(id, request));
    }

    @DeleteMapping("/deposits/{id}")
    public ResponseEntity<SavingsOverviewResponse> deleteDeposit(@PathVariable UUID id) {
        return ResponseEntity.ok(savingsService.deleteDeposit(id));
    }

    @PostMapping("/deposits/{id}/withdraw")
    public ResponseEntity<SavingsOverviewResponse> withdrawDeposit(@PathVariable UUID id,
                                                                   @Valid @RequestBody WithdrawDepositRequest request) {
        return ResponseEntity.ok(savingsService.withdrawDeposit(id, request));
    }

    @PostMapping("/deposits/{id}/undo-withdraw")
    public ResponseEntity<SavingsOverviewResponse> undoWithdrawDeposit(@PathVariable UUID id) {
        return ResponseEntity.ok(savingsService.undoWithdrawDeposit(id));
    }
}
