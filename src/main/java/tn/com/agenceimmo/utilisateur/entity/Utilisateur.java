package tn.com.agenceimmo.utilisateur.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.com.agenceimmo.commun.entity.EntiteAuditable;

@Entity
@Table(name = "utilisateur")
@Inheritance(strategy = InheritanceType.JOINED)

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public abstract class Utilisateur extends EntiteAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nom;
    private String prenom;
    @Column(unique = true, nullable = false)
    private String email;
    private String telephone;
    // Toujours haché (BCrypt)
    private String motDePasse;
    private boolean actif = true;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RoleUtilisateur role;
    // Augmente à la déconnexion et au changement de mot de passe : les anciens jetons sont alors refusés
    private int versionSession;

    public void invaliderSessions() {
        versionSession++;
    }
    private RoleUtilisateur roleUtilisateur;
    @Enumerated(EnumType.STRING)
    private RoleUtilisateur roleUtulisateur;

}
