package com.wevol.trip.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

public record UpdateTripStopRequest(
        @Min(value = 1, message = "Day number must be at least 1") Integer dayNumber,
        String time,
        @NotBlank(message = "Place name is required") String placeName,
        @Pattern(regexp = TripStopTypes.PATTERN, message = TripStopTypes.MESSAGE) String placeType,
        String address,
        String notes,
        BigDecimal cost,
        String currency
) {}
