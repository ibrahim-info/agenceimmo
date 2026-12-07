package tn.com.agenceimmo.bien.entity;

import jakarta.persistence.*;
import lombok.*;

// Dernier numéro attribué par année, pour générer les références BIEN-AAAA-NNNN.
@Entity
@Table(name = "compteur_reference")
@Getter
@NoArgsConstructor
public class CompteurReference {

    @Id
    private Integer annee;

    @Column(nullable = false)
    private int dernierNumero;
}
