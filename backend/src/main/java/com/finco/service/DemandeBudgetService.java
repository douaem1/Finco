package com.finco.service;

import com.finco.dto.DecisionDemandeBudgetRequest;
import com.finco.dto.DemandeBudgetRequest;
import com.finco.dto.DemandeBudgetResponse;
import com.finco.entity.Budget;
import com.finco.entity.DemandeAugmentationBudget;
import com.finco.entity.Utilisateur;
import com.finco.entity.enums.StatutDemandeBudget;
import com.finco.exception.ConflitMetierException;
import com.finco.exception.RegleMetierException;
import com.finco.exception.RessourceIntrouvableException;
import com.finco.repository.BudgetRepository;
import com.finco.repository.DemandeBudgetRepository;
import com.finco.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class DemandeBudgetService {

    private final DemandeBudgetRepository demandeRepository;
    private final BudgetRepository budgetRepository;
    private final UtilisateurRepository utilisateurRepository;

    public DemandeBudgetService(DemandeBudgetRepository demandeRepository,
                                BudgetRepository budgetRepository,
                                UtilisateurRepository utilisateurRepository) {
        this.demandeRepository = demandeRepository;
        this.budgetRepository = budgetRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    @Transactional(readOnly = true)
    public List<DemandeBudgetResponse> lister(String email, boolean controleur) {
        Utilisateur utilisateur = trouverUtilisateur(email);
        List<DemandeAugmentationBudget> demandes = controleur
                ? demandeRepository.findAllByOrderByDateCreationDesc()
                : demandeRepository.findByDemandeurIdOrderByDateCreationDesc(utilisateur.getId());
        return demandes.stream().map(DemandeBudgetResponse::de).toList();
    }

    public DemandeBudgetResponse creer(String email, DemandeBudgetRequest requete) {
        if (requete == null || requete.budgetId() == null) {
            throw new RegleMetierException("budgetId", "Le budget concerné est obligatoire.");
        }
        Budget budget = budgetRepository.findById(requete.budgetId())
                .orElseThrow(() -> new RessourceIntrouvableException("Budget introuvable."));
        BigDecimal montant = verifierMontant(requete.montantDemande());
        String motif = verifierMotif(requete.motif());
        if (montant.compareTo(budget.getMontantPrevu()) <= 0) {
            throw new RegleMetierException("montantDemande",
                    "Le montant demandé doit être supérieur au budget actuel.");
        }
        if (demandeRepository.existsByBudgetIdAndStatut(budget.getId(), StatutDemandeBudget.EN_ATTENTE)) {
            throw new ConflitMetierException("Une demande d'augmentation est déjà en attente pour ce budget.");
        }
        Utilisateur demandeur = trouverUtilisateur(email);
        DemandeAugmentationBudget demande = demandeRepository.save(
                new DemandeAugmentationBudget(budget, demandeur, budget.getMontantPrevu(), montant, motif));
        return DemandeBudgetResponse.de(demande);
    }

    public DemandeBudgetResponse decider(Long id, String email, DecisionDemandeBudgetRequest requete) {
        if (requete == null || requete.statut() == null) {
            throw new RegleMetierException("statut", "Une décision est obligatoire.");
        }
        if (requete.statut() == StatutDemandeBudget.EN_ATTENTE) {
            throw new RegleMetierException("statut", "La décision doit approuver ou refuser la demande.");
        }
        DemandeAugmentationBudget demande = demandeRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Demande de budget introuvable."));
        if (demande.getStatut() != StatutDemandeBudget.EN_ATTENTE) {
            throw new ConflitMetierException("Cette demande a déjà été traitée.");
        }
        if (requete.statut() == StatutDemandeBudget.APPROUVEE
                && demande.getMontantDemande().compareTo(demande.getBudget().getMontantPrevu()) <= 0) {
            throw new ConflitMetierException("Le budget a déjà été augmenté au montant demandé ou au-delà.");
        }
        Utilisateur decideur = trouverUtilisateur(email);
        demande.setDecideur(decideur);
        demande.setStatut(requete.statut());
        demande.setDateDecision(LocalDateTime.now());
        demande.setReponseControleur(requete.reponse() == null || requete.reponse().isBlank()
                ? null : requete.reponse().trim());
        return DemandeBudgetResponse.de(demandeRepository.save(demande));
    }

    private BigDecimal verifierMontant(BigDecimal montant) {
        if (montant == null || montant.signum() <= 0 || montant.scale() > 2
                || montant.precision() - montant.scale() > 13) {
            throw new RegleMetierException("montantDemande",
                    "Le montant demandé doit être positif, comporter au plus 2 décimales et 13 chiffres avant la virgule.");
        }
        return montant.setScale(2);
    }

    private String verifierMotif(String motif) {
        if (motif == null || motif.trim().length() < 5 || motif.trim().length() > 500) {
            throw new RegleMetierException("motif", "Le motif doit comporter entre 5 et 500 caractères.");
        }
        return motif.trim();
    }

    private Utilisateur trouverUtilisateur(String email) {
        return utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable."));
    }
}
