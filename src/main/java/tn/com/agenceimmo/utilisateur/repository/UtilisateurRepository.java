package tn.com.agenceimmo.utilisateur.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import tn.com.agenceimmo.utilisateur.entity.RoleUtilisateur;
import tn.com.agenceimmo.utilisateur.entity.Utilisateur;

import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByEmail(String email);

    boolean existsByRole(RoleUtilisateur role);

    @Query("select u from Utilisateur u where :role is null or u.role = :role")
    Page<Utilisateur> rechercher(RoleUtilisateur role, Pageable pageable);

    // Recherche par nom, prénom, email ou CIN (clients) dans les comptes d'un rôle
    @Query("""
            select u from Utilisateur u where u.role = :role and (:texte is null
            or lower(concat(u.prenom, ' ', u.nom, ' ', u.email)) like lower(concat('%', :texte, '%'))
            or (type(u) = Client and treat(u as Client).cin = :texte))""")
    Page<Utilisateur> rechercher(RoleUtilisateur role, String texte, Pageable pageable);
}
