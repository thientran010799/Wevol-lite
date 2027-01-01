package com.wevol.savings.repository;

import com.wevol.savings.entity.GoldPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface GoldPriceRepository extends JpaRepository<GoldPrice, GoldPrice.Key> {

    List<GoldPrice> findByCoupleId(UUID coupleId);

    // One statement, so two first saves cannot collide and an unchanged price still gets a new time.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            INSERT INTO gold_prices (couple_id, gold_type, price_per_chi, updated_at)
            VALUES (:coupleId, :goldType, :pricePerChi, now())
            ON CONFLICT (couple_id, gold_type)
            DO UPDATE SET price_per_chi = EXCLUDED.price_per_chi, updated_at = EXCLUDED.updated_at
            """, nativeQuery = true)
    void upsert(UUID coupleId, String goldType, BigDecimal pricePerChi);
}
