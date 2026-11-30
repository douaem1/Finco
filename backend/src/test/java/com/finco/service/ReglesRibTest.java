package com.finco.service;

import com.finco.exception.RegleMetierException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Règles du RIB marocain : normalisation, code banque et clé de contrôle. */
class ReglesRibTest {

    /** RIB valide construit par le calcul : 22 chiffres + clé 34 (voir formule dans ReglesRib). */
    private static final String RIB_VALIDE = "123456789012345678901234";

    @Test
    void normaliserRetireEspacesPointsEtTirets() {
        assertEquals("123456789012345678901234", ReglesRib.normaliser("1234 5678-9012.3456 7890 1234"));
        assertNull(ReglesRib.normaliser(null));
        assertNull(ReglesRib.normaliser("   "));
        RegleMetierException e = assertThrows(RegleMetierException.class,
                () -> ReglesRib.normaliser("1234A"));
        assertEquals("rib", e.getChamp());
    }

    @Test
    void codeBanqueTroisPremiersChiffres() {
        assertEquals("123", ReglesRib.codeBanque(RIB_VALIDE));
        assertNull(ReglesRib.codeBanque("12"));
        assertNull(ReglesRib.codeBanque("   "));
    }

    @Test
    void cleValide() {
        assertTrue(ReglesRib.cleValide(RIB_VALIDE));
        assertTrue(ReglesRib.cleValide("1234 5678 9012 3456 7890 1234"));
        assertFalse(ReglesRib.cleValide("123456789012345678901235"));
        assertFalse(ReglesRib.cleValide("12345678901234567890123"));
        assertFalse(ReglesRib.cleValide("1234567890123456789012AB"));
        assertFalse(ReglesRib.cleValide(null));
    }
}
