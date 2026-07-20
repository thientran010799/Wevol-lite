package com.wevol.trip.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.UUID;

public record TripChecklistItemResponse(
        UUID id,
        UUID tripId,
        String title,
        String category,
        @JsonProperty("isDone") boolean isDone,
        int position,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
