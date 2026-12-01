package com.finco.controller;

import com.finco.dto.DecisionDemandeBudgetRequest;
import com.finco.dto.DemandeBudgetRequest;
import com.finco.dto.DemandeBudgetResponse;
import com.finco.service.DemandeBudgetService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/demandes-budget")
public class DemandeBudgetController {

    private final DemandeBudgetService service;

    public DemandeBudgetController(DemandeBudgetService service) {
        this.service = service;
    }

    @GetMapping
    public List<DemandeBudgetResponse> lister(Authentication authentication) {
        boolean controleur = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CONTROLEUR"));
        return service.lister(authentication.getName(), controleur);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DemandeBudgetResponse creer(@Valid @RequestBody DemandeBudgetRequest requete,
                                       Authentication authentication) {
        return service.creer(authentication.getName(), requete);
    }

    @PutMapping("/{id}/decision")
    public DemandeBudgetResponse decider(@PathVariable Long id,
                                         @Valid @RequestBody DecisionDemandeBudgetRequest requete,
                                         Authentication authentication) {
        return service.decider(id, authentication.getName(), requete);
    }
}
