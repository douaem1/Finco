package com.finco.entity;

import com.finco.entity.enums.StatutDemandeBudget;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "demande_augmentation_budget")
public class DemandeAugmentationBudget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "budget_id", nullable = false)
    private Budget budget;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "demandeur_id", nullable = false)
    private Utilisateur demandeur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decideur_id")
    private Utilisateur decideur;

    @Column(name = "montant_demande", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantDemande;

    @Column(name = "montant_actuel", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantActuel;

    @Column(nullable = false, length = 500)
    private String motif;

    @Column(name = "reponse_controleur", length = 1000)
    private String reponseControleur;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutDemandeBudget statut = StatutDemandeBudget.EN_ATTENTE;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @Column(name = "date_decision")
    private LocalDateTime dateDecision;

    protected DemandeAugmentationBudget() {
    }

    public DemandeAugmentationBudget(Budget budget, Utilisateur demandeur, BigDecimal montantActuel,
                                     BigDecimal montantDemande, String motif) {
        this.budget = budget;
        this.demandeur = demandeur;
        this.montantActuel = montantActuel;
        this.montantDemande = montantDemande;
        this.motif = motif;
        this.statut = StatutDemandeBudget.EN_ATTENTE;
    }

    @PrePersist
    void avantInsertion() {
        if (dateCreation == null) dateCreation = LocalDateTime.now();
    }

    @PreUpdate
    void avantMiseAJour() {
        if (statut != StatutDemandeBudget.EN_ATTENTE && dateDecision == null) dateDecision = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Budget getBudget() { return budget; }
    public Utilisateur getDemandeur() { return demandeur; }
    public Utilisateur getDecideur() { return decideur; }
    public void setDecideur(Utilisateur decideur) { this.decideur = decideur; }
    public BigDecimal getMontantDemande() { return montantDemande; }
    public BigDecimal getMontantActuel() { return montantActuel; }
    public String getMotif() { return motif; }
    public String getReponseControleur() { return reponseControleur; }
    public void setReponseControleur(String reponseControleur) { this.reponseControleur = reponseControleur; }
    public StatutDemandeBudget getStatut() { return statut; }
    public void setStatut(StatutDemandeBudget statut) { this.statut = statut; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public LocalDateTime getDateDecision() { return dateDecision; }
    public void setDateDecision(LocalDateTime dateDecision) { this.dateDecision = dateDecision; }
}
