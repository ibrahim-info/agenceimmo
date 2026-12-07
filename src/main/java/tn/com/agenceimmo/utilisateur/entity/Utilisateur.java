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
    @Enumerated(EnumType.STRING)
    private RoleUtilisateur roleUtulisateur;

}
