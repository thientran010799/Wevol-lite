package com.wevol.trip.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Partial update: a {@code null} field means "leave unchanged".
 * An empty {@code category} string clears the category.
 */
public record UpdateChecklistItemRequest(
        @Size(max = 255, message = "Title must be at most 255 characters")
        String title,

        @Pattern(regexp = "documents|packing|booking|money|",
                message = "Category must be one of documents, packing, booking, money")
        String category,

        @JsonProperty("isDone") Boolean isDone
) {}
