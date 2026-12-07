package com.finco.dto;

import com.finco.entity.enums.StatutReclamation;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TraitementReclamationRequest(
        @NotNull StatutReclamation statut,
        @Size(max = 2000) String reponse
) {
}
