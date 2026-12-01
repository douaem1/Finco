package com.finco.dto;

import com.finco.entity.Reclamation;

import java.time.LocalDateTime;

public record ReclamationResponse(
        Long id,
        String sujet,
        String description,
        String reponse,
        String statut,
        String auteur,
        String emailAuteur,
        LocalDateTime dateCreation,
        LocalDateTime dateMiseAJour
) {
    public static ReclamationResponse de(Reclamation reclamation) {
        return new ReclamationResponse(
                reclamation.getId(),
                reclamation.getSujet(),
                reclamation.getDescription(),
                reclamation.getReponse(),
                reclamation.getStatut().name(),
                reclamation.getAuteur().getNomComplet(),
                reclamation.getAuteur().getEmail(),
                reclamation.getDateCreation(),
                reclamation.getDateMiseAJour()
        );
    }
}
