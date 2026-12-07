package com.finco.repository;

import com.finco.entity.Utilisateur;
import com.finco.entity.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

/** Accès aux utilisateurs. Implémentation générée par Spring Data JPA. */
@Repository
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    /** SELECT * FROM utilisateur WHERE email = ? — utilisé à la connexion. */
    Optional<Utilisateur> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Utilisateur> findAllByOrderByNomAscPrenomAsc();

    @Query("select u.role, u.actif, count(u) from Utilisateur u group by u.role, u.actif")
    List<Object[]> compterParRoleEtStatut();

    /** Utilisateurs actifs d'un rôle donné — cible des notifications par rôle. */
    List<Utilisateur> findByRoleAndActifTrue(Role role);
}
