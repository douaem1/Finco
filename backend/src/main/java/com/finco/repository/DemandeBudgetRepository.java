package com.finco.repository;

import com.finco.entity.DemandeAugmentationBudget;
import com.finco.entity.enums.StatutDemandeBudget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DemandeBudgetRepository extends JpaRepository<DemandeAugmentationBudget, Long> {
    List<DemandeAugmentationBudget> findAllByOrderByDateCreationDesc();
    List<DemandeAugmentationBudget> findByDemandeurIdOrderByDateCreationDesc(Long demandeurId);
    boolean existsByBudgetIdAndStatut(Long budgetId, StatutDemandeBudget statut);
    boolean existsByBudgetId(Long budgetId);
}
