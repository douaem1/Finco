package com.finco.repository;

import com.finco.entity.CompteurNumerotation;
import com.finco.entity.enums.TypeFacture;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CompteurNumerotationRepository extends JpaRepository<CompteurNumerotation, Long> {

    /** Lecture verrouillée (pessimiste) du compteur : sérialise les incréments concurrents. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CompteurNumerotation c where c.type = :type and c.annee = :annee")
    Optional<CompteurNumerotation> findForUpdate(@Param("type") TypeFacture type, @Param("annee") int annee);
}
