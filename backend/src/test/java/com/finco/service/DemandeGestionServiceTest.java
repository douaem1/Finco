package com.finco.service;

import com.finco.dto.DecisionDemandeBudgetRequest;
import com.finco.dto.DemandeBudgetRequest;
import com.finco.dto.DemandeBudgetResponse;
import com.finco.dto.TraitementReclamationRequest;
import com.finco.entity.Budget;
import com.finco.entity.CentreCout;
import com.finco.entity.DemandeAugmentationBudget;
import com.finco.entity.Utilisateur;
import com.finco.entity.enums.Role;
import com.finco.entity.enums.StatutDemandeBudget;
import com.finco.entity.enums.StatutReclamation;
import com.finco.exception.ConflitMetierException;
import com.finco.exception.RegleMetierException;
import com.finco.repository.BudgetRepository;
import com.finco.repository.DemandeBudgetRepository;
import com.finco.repository.ReclamationRepository;
import com.finco.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemandeGestionServiceTest {

    @Mock
    private DemandeBudgetRepository demandeBudgetRepository;
    @Mock
    private BudgetRepository budgetRepository;
    @Mock
    private ReclamationRepository reclamationRepository;
    @Mock
    private UtilisateurRepository utilisateurRepository;

    private DemandeBudgetService demandeBudgetService;
    private ReclamationService reclamationService;
    private Budget budget;

    @BeforeEach
    void setup() {
        demandeBudgetService = new DemandeBudgetService(
                demandeBudgetRepository, budgetRepository, utilisateurRepository);
        reclamationService = new ReclamationService(reclamationRepository, utilisateurRepository);
        CentreCout centre = new CentreCout("ADM", "Administration", true);
        centre.setId(5L);
        budget = new Budget(2026, new BigDecimal("1000.00"), centre);
        budget.setId(9L);
    }

    @Test
    void demandeBudget_refuseUnMontantQuiNestPasUneAugmentation() {
        when(budgetRepository.findById(9L)).thenReturn(Optional.of(budget));

        assertThrows(RegleMetierException.class, () -> demandeBudgetService.creer(
                "comptable@finco.ma",
                new DemandeBudgetRequest(9L, new BigDecimal("1000.00"), "Motif valable")));

        verify(demandeBudgetRepository, never()).save(any());
    }

    @Test
    void decisionApprouvee_neModifiePasLeBudget() {
        Utilisateur demandeur = new Utilisateur("Doe", "Jane", "jane@finco.ma", "hash", Role.COMPTABLE);
        Utilisateur controleur = new Utilisateur("Rami", "Amine", "amine@finco.ma", "hash", Role.CONTROLEUR);
        DemandeAugmentationBudget demande = new DemandeAugmentationBudget(
                budget, demandeur, budget.getMontantPrevu(), new BigDecimal("1200.00"), "Hausse des charges");
        when(demandeBudgetRepository.findById(1L)).thenReturn(Optional.of(demande));
        when(utilisateurRepository.findByEmail("amine@finco.ma")).thenReturn(Optional.of(controleur));
        when(demandeBudgetRepository.save(any(DemandeAugmentationBudget.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DemandeBudgetResponse reponse = demandeBudgetService.decider(
                1L, "amine@finco.ma",
                new DecisionDemandeBudgetRequest(StatutDemandeBudget.APPROUVEE, "Approuvée"));

        assertEquals("APPROUVEE", reponse.statut());
        assertEquals(new BigDecimal("1000.00"), budget.getMontantPrevu());
        verify(budgetRepository, never()).save(any());
    }

    @Test
    void clotureReclamation_exigeUneReponseAdmin() {
        assertThrows(RegleMetierException.class, () -> reclamationService.traiter(
                3L, "admin@finco.ma",
                new TraitementReclamationRequest(StatutReclamation.RESOLUE, "  ")));

        verify(reclamationRepository, never()).findById(3L);
    }

    @Test
    void demandeBudgetDejaEnAttente_bloqueUneNouvelleDemande() {
        when(budgetRepository.findById(9L)).thenReturn(Optional.of(budget));
        when(demandeBudgetRepository.existsByBudgetIdAndStatut(9L, StatutDemandeBudget.EN_ATTENTE))
                .thenReturn(true);

        assertThrows(ConflitMetierException.class, () -> demandeBudgetService.creer(
                "comptable@finco.ma",
                new DemandeBudgetRequest(9L, new BigDecimal("1200.00"), "Hausse des charges")));

        verify(demandeBudgetRepository, never()).save(any());
    }
}
