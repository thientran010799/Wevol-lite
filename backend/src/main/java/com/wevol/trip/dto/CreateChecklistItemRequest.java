package com.wevol.trip.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateChecklistItemRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 255, message = "Title must be at most 255 characters")
        String title,

        @Pattern(regexp = "documents|packing|booking|money",
                message = "Category must be one of documents, packing, booking, money")
        String category
) {}
