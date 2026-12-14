package tn.com.agenceimmo.utilisateur.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import tn.com.agenceimmo.utilisateur.entity.RoleUtilisateur;
import tn.com.agenceimmo.utilisateur.entity.Utilisateur;

import java.util.Optional;
import java.util.List;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByEmail(String email);

    boolean existsByRole(RoleUtilisateur role);

    List<Utilisateur> findAllByRoleAndActifTrue(RoleUtilisateur role);

    @Query("select u from Utilisateur u where :role is null or u.role = :role")
    Page<Utilisateur> rechercher(RoleUtilisateur role, Pageable pageable);
}
