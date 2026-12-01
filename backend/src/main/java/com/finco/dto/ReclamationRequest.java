package com.finco.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReclamationRequest(
        @NotBlank @Size(max = 150) String sujet,
        @NotBlank @Size(min = 10, max = 2000) String description
) {
}
