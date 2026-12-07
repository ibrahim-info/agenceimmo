package tn.com.agenceimmo.utilisateur.entity;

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

    // Un propriétaire peut posséder un ou plusieurs biens

    @OneToMany(mappedBy = "proprietaire", cascade = CascadeType.ALL)
    @JsonIgnore
    private List<Bien> biens;
}

