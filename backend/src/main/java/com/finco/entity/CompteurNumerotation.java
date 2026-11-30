package com.finco.entity;

import com.finco.entity.enums.TypeFacture;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Compteur de numérotation des factures, par type et par exercice (année).
 * Une ligne = la dernière valeur attribuée pour un couple (type, année) ;
 * l'incrément est protégé par un verrou pessimiste pour éviter tout trou/doublon.
 */
@Entity
@Table(name = "numerotation", uniqueConstraints = {
        @UniqueConstraint(name = "uk_numerotation_type_annee", columnNames = {"type", "annee"})
})
public class CompteurNumerotation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 10)
    private TypeFacture type;

    @Column(nullable = false)
    private int annee;

    @Column(name = "derniere_valeur", nullable = false)
    private long derniereValeur;

    public CompteurNumerotation() {
    }

    public CompteurNumerotation(TypeFacture type, int annee, long derniereValeur) {
        this.type = type;
        this.annee = annee;
        this.derniereValeur = derniereValeur;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TypeFacture getType() {
        return type;
    }

    public void setType(TypeFacture type) {
        this.type = type;
    }

    public int getAnnee() {
        return annee;
    }

    public void setAnnee(int annee) {
        this.annee = annee;
    }

    public long getDerniereValeur() {
        return derniereValeur;
    }

    public void setDerniereValeur(long derniereValeur) {
        this.derniereValeur = derniereValeur;
    }
}
