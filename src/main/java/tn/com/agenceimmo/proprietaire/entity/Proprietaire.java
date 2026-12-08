package tn.com.agenceimmo.proprietaire.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.commun.entity.EntiteAuditable;

import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "proprietaire", indexes = @Index(columnList = "nom"))
@Getter
@Setter
@NoArgsConstructor
public class Proprietaire extends EntiteAuditable
{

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

    @Column(name = "date_inscription")
    private LocalDate dateInscription = LocalDate.now();

    // Un propriétaire peut posséder plusieurs biens
    @OneToMany(mappedBy = "proprietaire", cascade = CascadeType.ALL)
    @JsonIgnore
    private List<Bien> biens;

    public String getNomComplet() {
        if (raisonSociale != null && !raisonSociale.isBlank()) {
            return raisonSociale;
        }
        return (prenom != null ? prenom + " " : "") + (nom != null ? nom : "");
    }
}


