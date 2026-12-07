package tn.com.agenceimmo.proprietaire.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.com.agenceimmo.commun.entity.EntiteAuditable;

import java.time.LocalDate;

@Entity
@Table(name = "proprietaire", indexes = @Index(columnList = "nom"))
@Getter
@Setter
@NoArgsConstructor
public class Proprietaire extends EntiteAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypePersonne typePersonne;

    // Personne physique
    private String nom;
    private String prenom;
    @Column(unique = true, length = 8)
    private String cin;

    // Personne morale
    private String raisonSociale;
    @Column(unique = true, length = 30)
    private String matriculeFiscal;

    @Column(unique = true)
    private String email;

    @Column(nullable = false, length = 20)
    private String telephone;

    private String adresse;

    @Column(nullable = false)
    private boolean actif = true;

    @Column(nullable = false)
    private LocalDate dateInscription = LocalDate.now();

    public String getNomComplet() {
        return typePersonne == TypePersonne.MORALE ? raisonSociale : prenom + " " + nom;
    }
}
