package com.finco.controller;

import com.finco.dto.ReclamationRequest;
import com.finco.dto.ReclamationResponse;
import com.finco.dto.TraitementReclamationRequest;
import com.finco.service.ReclamationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reclamations")
public class ReclamationController {

    private final ReclamationService service;

    public ReclamationController(ReclamationService service) {
        this.service = service;
    }

    @GetMapping
    public List<ReclamationResponse> lister(Authentication authentication) {
        boolean administrateur = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return service.lister(authentication.getName(), administrateur);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReclamationResponse creer(@Valid @RequestBody ReclamationRequest requete,
                                     Authentication authentication) {
        return service.creer(authentication.getName(), requete);
    }

    @PatchMapping("/{id}")
    public ReclamationResponse traiter(@PathVariable Long id,
                                       @Valid @RequestBody TraitementReclamationRequest requete,
                                       Authentication authentication) {
        return service.traiter(id, authentication.getName(), requete);
    }
}
