package com.finco.dto;

import com.finco.entity.DemandeAugmentationBudget;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DemandeBudgetResponse(
        Long id,
        Long budgetId,
        String codeCentre,
        String libelleCentre,
        int annee,
        BigDecimal montantActuel,
        BigDecimal montantDemande,
        String motif,
        String statut,
        String reponseControleur,
        String demandeur,
        LocalDateTime dateCreation,
        LocalDateTime dateDecision
) {
    public static DemandeBudgetResponse de(DemandeAugmentationBudget demande) {
        return new DemandeBudgetResponse(
                demande.getId(),
                demande.getBudget().getId(),
                demande.getBudget().getCentreCout().getCode(),
                demande.getBudget().getCentreCout().getLibelle(),
                demande.getBudget().getAnnee(),
                demande.getMontantActuel(),
                demande.getMontantDemande(),
                demande.getMotif(),
                demande.getStatut().name(),
                demande.getReponseControleur(),
                demande.getDemandeur().getNomComplet(),
                demande.getDateCreation(),
                demande.getDateDecision()
        );
    }

}
