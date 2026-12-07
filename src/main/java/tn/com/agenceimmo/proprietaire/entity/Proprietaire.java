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
public class Proprietaire extends EntiteAuditable {

@Table(name = "proprietaires")
@Data @NoArgsConstructor @AllArgsConstructor
public class Proprietaire {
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

    // Un propriétaire peut posséder plusieurs biens
    @OneToMany(mappedBy = "proprietaire", cascade = CascadeType.ALL)
    @JsonIgnore
    private List<Bien> biens;
}

    @Id
    private Long id;
    @Column(nullable = false)
    private LocalDate dateInscription = LocalDate.now();

    public String getNomComplet() {
        TypePersonne typePersonne = null;
        return typePersonne == TypePersonne.MORALE ? raisonSociale : prenom + " " + nom;
    }
}
