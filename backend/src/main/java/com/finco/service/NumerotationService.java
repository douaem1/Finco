package com.finco.service;

import com.finco.entity.CompteurNumerotation;
import com.finco.entity.enums.TypeFacture;
import com.finco.exception.ConflitMetierException;
import com.finco.repository.CompteurNumerotationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Numérotation automatique des factures : chronologique, sans trou, par exercice
 * (année) et par type. Vente "FAC-{année}-{0001}", achat "ACH-{année}-{0001}".
 *
 * La lecture du compteur est verrouillée (pessimiste) afin que deux créations
 * concurrentes ne puissent pas produire le même numéro.
 */
@Service
@Transactional
public class NumerotationService {

    private static final int TENTATIVES_MAX = 3;

    private final CompteurNumerotationRepository compteurRepository;

    public NumerotationService(CompteurNumerotationRepository compteurRepository) {
        this.compteurRepository = compteurRepository;
    }

    /** Génère le prochain numéro pour le type et l'année donnés. */
    public String generer(TypeFacture type, int annee) {
        for (int tentative = 0; tentative < TENTATIVES_MAX; tentative++) {
            CompteurNumerotation compteur = compteurRepository.findForUpdate(type, annee).orElse(null);
            if (compteur == null) {
                try {
                    compteur = compteurRepository.saveAndFlush(new CompteurNumerotation(type, annee, 0));
                } catch (DataIntegrityViolationException e) {
                    // Course sur la contrainte unique : un appel concurrent a créé le compteur, on relit.
                    continue;
                }
            }
            compteur.setDerniereValeur(compteur.getDerniereValeur() + 1);
            compteurRepository.save(compteur);
            return formater(type, annee, compteur.getDerniereValeur());
        }
        throw new ConflitMetierException("numero", "Impossible de générer un numéro de facture (concurrence).");
    }

    /** Construit un numéro "FAC-{année}-{0001}" (vente) ou "ACH-{année}-{0001}" (achat). */
    static String formater(TypeFacture type, int annee, long valeur) {
        String prefixe = type == TypeFacture.VENTE ? "FAC" : "ACH";
        return String.format("%s-%d-%04d", prefixe, annee, valeur);
    }
}
