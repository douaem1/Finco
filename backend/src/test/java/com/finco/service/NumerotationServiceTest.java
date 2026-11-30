package com.finco.service;

import com.finco.entity.enums.TypeFacture;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Formatage des numéros de facture générés automatiquement. */
class NumerotationServiceTest {

    @Test
    void formaterVente() {
        assertEquals("FAC-2026-0001", NumerotationService.formater(TypeFacture.VENTE, 2026, 1));
        assertEquals("FAC-2026-0000", NumerotationService.formater(TypeFacture.VENTE, 2026, 0));
    }

    @Test
    void formaterAchat() {
        assertEquals("ACH-2026-0001", NumerotationService.formater(TypeFacture.ACHAT, 2026, 1));
        assertEquals("ACH-2026-12345", NumerotationService.formater(TypeFacture.ACHAT, 2026, 12345));
    }
}
