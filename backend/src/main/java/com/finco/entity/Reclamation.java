package com.finco.entity;

import com.finco.entity.enums.StatutReclamation;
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

import java.time.LocalDateTime;

@Entity
@Table(name = "reclamation")
public class Reclamation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "auteur_id", nullable = false)
    private Utilisateur auteur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "admin_id")
    private Utilisateur administrateur;

    @Column(nullable = false, length = 150)
    private String sujet;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(length = 2000)
    private String reponse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutReclamation statut = StatutReclamation.NOUVELLE;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @Column(name = "date_mise_a_jour", nullable = false)
    private LocalDateTime dateMiseAJour;

    protected Reclamation() {
    }

    public Reclamation(Utilisateur auteur, String sujet, String description) {
        this.auteur = auteur;
        this.sujet = sujet;
        this.description = description;
        this.statut = StatutReclamation.NOUVELLE;
    }

    @PrePersist
    void avantInsertion() {
        LocalDateTime maintenant = LocalDateTime.now();
        if (dateCreation == null) dateCreation = maintenant;
        dateMiseAJour = maintenant;
    }

    @PreUpdate
    void avantMiseAJour() {
        dateMiseAJour = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Utilisateur getAuteur() { return auteur; }
    public Utilisateur getAdministrateur() { return administrateur; }
    public void setAdministrateur(Utilisateur administrateur) { this.administrateur = administrateur; }
    public String getSujet() { return sujet; }
    public String getDescription() { return description; }
    public String getReponse() { return reponse; }
    public void setReponse(String reponse) { this.reponse = reponse; }
    public StatutReclamation getStatut() { return statut; }
    public void setStatut(StatutReclamation statut) { this.statut = statut; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public LocalDateTime getDateMiseAJour() { return dateMiseAJour; }
}
