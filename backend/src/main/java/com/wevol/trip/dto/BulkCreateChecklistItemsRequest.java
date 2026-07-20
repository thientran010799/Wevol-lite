package com.wevol.trip.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BulkCreateChecklistItemsRequest(
        @NotEmpty(message = "At least one item is required")
        @Valid List<CreateChecklistItemRequest> items
) {}
