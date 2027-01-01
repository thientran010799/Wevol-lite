package com.wevol.savings.repository;

import com.wevol.savings.entity.GoldHolding;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GoldHoldingRepository extends JpaRepository<GoldHolding, UUID> {
    List<GoldHolding> findByCoupleId(UUID coupleId);
    Optional<GoldHolding> findByIdAndCoupleId(UUID id, UUID coupleId);
}
