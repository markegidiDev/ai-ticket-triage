package com.aitickettriage.api.dto;

import com.aitickettriage.domain.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(min = 20, max = 5000) String description,
        Priority priority
) {
}
