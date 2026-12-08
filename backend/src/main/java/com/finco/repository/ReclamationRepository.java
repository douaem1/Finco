package com.finco.repository;

import com.finco.entity.Reclamation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReclamationRepository extends JpaRepository<Reclamation, Long> {
    List<Reclamation> findAllByOrderByDateMiseAJourDesc();
    List<Reclamation> findByAuteurIdOrderByDateMiseAJourDesc(Long auteurId);
    boolean existsBySujet(String sujet);
}
