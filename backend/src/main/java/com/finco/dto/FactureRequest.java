package com.finco.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FactureRequest(
        LocalDate dateFacture,
        String type,
        BigDecimal montantHT,
        BigDecimal tauxTVA,
        Long tiersId,
        String numeroFournisseur,
        LocalDate dateEcheance
) {
}
