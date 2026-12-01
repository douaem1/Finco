package com.finco.dto;

import com.finco.entity.enums.StatutDemandeBudget;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DecisionDemandeBudgetRequest(
        @NotNull StatutDemandeBudget statut,
        @Size(max = 1000) String reponse
) {
}
