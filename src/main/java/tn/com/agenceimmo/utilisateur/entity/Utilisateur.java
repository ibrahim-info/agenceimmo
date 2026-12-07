package tn.com.agenceimmo.utilisateur.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "utilisateur")
@Inheritance(strategy = InheritanceType.JOINED)

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public abstract class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nom;
    private String prenom;
    @Column(unique = true, nullable = false)
    private String email;
    private String telephone;
    private String motDePasse;
    private boolean actif = true;
    private RoleUtilisateur roleUtilisateur;

/* si vous etes d'accord, on pourait la classe Utilisateur qui est la classe mère de cette
    manière ci-dessous
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nom;
    private String prenom;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String motDePasse;

    private String telephone;
    private boolean actif = true;

    @Enumerated(EnumType.STRING)
    private RoleUtilisateur roleUtulisateur ; */
}
