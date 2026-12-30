package com.wevol.savings.repository;

import com.wevol.savings.entity.BankDeposit;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BankDepositRepository extends JpaRepository<BankDeposit, UUID> {
    List<BankDeposit> findByCoupleId(UUID coupleId);

    // Deposits have no version, so changes to one row wait for each other. Otherwise an edit
    // saved at the same moment as a withdrawal would silently erase it.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<BankDeposit> findByIdAndCoupleId(UUID id, UUID coupleId);
}
