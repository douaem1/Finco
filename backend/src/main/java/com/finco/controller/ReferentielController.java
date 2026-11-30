package com.finco.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

/**
 * Référentiels de consultation (listes de valeurs).
 * Les banques marocaines (code banque -> nom) sont chargées une seule fois au démarrage.
 */
@RestController
@RequestMapping("/api/referentiel")
public class ReferentielController {

    private final Map<String, String> banques;

    public ReferentielController(ObjectMapper objectMapper) throws IOException {
        try (InputStream flux = new ClassPathResource("banques-maroc.json").getInputStream()) {
            this.banques = objectMapper.readValue(flux, new TypeReference<Map<String, String>>() {
            });
        }
    }

    /** Code banque (3 chiffres) -> nom de la banque. */
    @GetMapping("/banques")
    public Map<String, String> banques() {
        return banques;
    }
}
