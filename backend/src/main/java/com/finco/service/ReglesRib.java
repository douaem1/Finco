package com.finco.service;

import com.finco.exception.RegleMetierException;

import java.math.BigInteger;

/**
 * Règles de contrôle du RIB marocain (24 chiffres : 3 premiers = code banque,
 * 2 derniers = clé de contrôle).
 *
 * Classe utilitaire (méthodes statiques) : ce n'est pas un Bean, elle ne dépend de rien.
 * Les espaces, points et tirets saisis pour la lisibilité sont retirés avant contrôle.
 */
final class ReglesRib {

    private ReglesRib() {
    }

    /**
     * Normalise un RIB : null/blanc -> null ; sinon retire les espaces, points et
     * tirets. Tout caractère restant non numérique est refusé.
     *
     * @return la suite de chiffres, ou null si rien n'est saisi
     */
    static String normaliser(String rib) {
        if (rib == null || rib.isBlank()) {
            return null;
        }
        String chiffres = rib.replaceAll("[\\s.\\-]", "");
        if (!chiffres.matches("[0-9]+")) {
            throw new RegleMetierException("rib", "Le RIB ne doit comporter que des chiffres.");
        }
        return chiffres;
    }

    /** Les 3 premiers chiffres du RIB normalisé (code banque), ou null si le RIB est trop court. */
    static String codeBanque(String rib) {
        String chiffres = normaliser(rib);
        if (chiffres == null || chiffres.length() < 3) {
            return null;
        }
        return chiffres.substring(0, 3);
    }

    /**
     * Vérifie la clé de contrôle (2 derniers chiffres).
     * Renvoie false si le RIB n'est pas normalisable, si sa longueur est différente
     * de 24, ou si la clé calculée ne correspond pas à celle du RIB.
     */
    static boolean cleValide(String rib) {
        String chiffres;
        try {
            chiffres = normaliser(rib);
        } catch (RegleMetierException e) {
            return false;
        }
        if (chiffres == null || chiffres.length() != 24) {
            return false;
        }
        BigInteger nombre = new BigInteger(chiffres.substring(0, 22));
        BigInteger reste = nombre.multiply(BigInteger.valueOf(100)).mod(BigInteger.valueOf(97));
        int cle = reste.signum() == 0 ? 97 : 97 - reste.intValue();
        // Formule à confirmer — Bank Al-Maghrib
        return cle == Integer.parseInt(chiffres.substring(22, 24));
    }
}
