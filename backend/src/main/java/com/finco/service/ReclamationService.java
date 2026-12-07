package com.finco.service;

import com.finco.dto.ReclamationRequest;
import com.finco.dto.ReclamationResponse;
import com.finco.dto.TraitementReclamationRequest;
import com.finco.entity.Reclamation;
import com.finco.entity.Utilisateur;
import com.finco.entity.enums.StatutReclamation;
import com.finco.exception.ConflitMetierException;
import com.finco.exception.RegleMetierException;
import com.finco.exception.RessourceIntrouvableException;
import com.finco.repository.ReclamationRepository;
import com.finco.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ReclamationService {

    private final ReclamationRepository reclamationRepository;
    private final UtilisateurRepository utilisateurRepository;

    public ReclamationService(ReclamationRepository reclamationRepository,
                              UtilisateurRepository utilisateurRepository) {
        this.reclamationRepository = reclamationRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    @Transactional(readOnly = true)
    public List<ReclamationResponse> lister(String email, boolean administrateur) {
        Utilisateur auteur = trouverUtilisateur(email);
        List<Reclamation> reclamations = administrateur
                ? reclamationRepository.findAllByOrderByDateMiseAJourDesc()
                : reclamationRepository.findByAuteurIdOrderByDateMiseAJourDesc(auteur.getId());
        return reclamations.stream().map(ReclamationResponse::de).toList();
    }

    public ReclamationResponse creer(String email, ReclamationRequest requete) {
        if (requete == null || requete.sujet() == null || requete.sujet().isBlank()
                || requete.sujet().trim().length() > 150) {
            throw new RegleMetierException("sujet", "Le sujet est obligatoire et limité à 150 caractères.");
        }
        if (requete.description() == null || requete.description().trim().length() < 10
                || requete.description().trim().length() > 2000) {
            throw new RegleMetierException("description",
                    "La description doit comporter entre 10 et 2 000 caractères.");
        }
        Reclamation reclamation = new Reclamation(trouverUtilisateur(email),
                requete.sujet().trim(), requete.description().trim());
        return ReclamationResponse.de(reclamationRepository.save(reclamation));
    }

    public ReclamationResponse traiter(Long id, String email, TraitementReclamationRequest requete) {
        if (requete == null || requete.statut() == null) {
            throw new RegleMetierException("statut", "Un statut est obligatoire.");
        }
        if (requete.statut() == StatutReclamation.NOUVELLE) {
            throw new RegleMetierException("statut", "Une réclamation ne peut pas revenir à l'état nouvelle.");
        }
        String reponse = requete.reponse() == null ? "" : requete.reponse().trim();
        if ((requete.statut() == StatutReclamation.RESOLUE || requete.statut() == StatutReclamation.REJETEE)
                && reponse.isBlank()) {
            throw new RegleMetierException("reponse", "Une réponse est obligatoire pour clôturer une réclamation.");
        }
        Reclamation reclamation = reclamationRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Réclamation introuvable."));
        if (reclamation.getStatut() == StatutReclamation.RESOLUE
                || reclamation.getStatut() == StatutReclamation.REJETEE) {
            throw new ConflitMetierException("Cette réclamation est déjà clôturée.");
        }
        reclamation.setAdministrateur(trouverUtilisateur(email));
        reclamation.setStatut(requete.statut());
        reclamation.setReponse(reponse.isBlank() ? null : reponse);
        return ReclamationResponse.de(reclamationRepository.save(reclamation));
    }

    private Utilisateur trouverUtilisateur(String email) {
        return utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable."));
    }
}
