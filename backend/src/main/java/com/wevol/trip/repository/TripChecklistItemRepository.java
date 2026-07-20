package com.wevol.trip.repository;

import com.wevol.trip.entity.TripChecklistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TripChecklistItemRepository extends JpaRepository<TripChecklistItem, UUID> {

    Optional<TripChecklistItem> findByIdAndTripId(UUID id, UUID tripId);

    List<TripChecklistItem> findByTripIdOrderByPositionAsc(UUID tripId);

    @Query("SELECT COALESCE(MAX(c.position), -1) FROM TripChecklistItem c WHERE c.trip.id = :tripId")
    int findMaxPositionByTripId(UUID tripId);
}
