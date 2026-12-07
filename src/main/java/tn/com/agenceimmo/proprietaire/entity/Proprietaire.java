package tn.com.agenceimmo.proprietaire.entity;

import tn.com.agenceimmo.bien.entity.Bien;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.util.List;

@Entity
@Table(name = "proprietaires")
@Data @NoArgsConstructor @AllArgsConstructor
public class Proprietaire {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private String adresse;

    // Un propriétaire peut posséder plusieurs biens
    @OneToMany(mappedBy = "proprietaire", cascade = CascadeType.ALL)
    @JsonIgnore
    private List<Bien> biens;
}

