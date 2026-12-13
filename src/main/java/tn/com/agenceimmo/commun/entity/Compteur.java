package tn.com.agenceimmo.commun.entity;

import jakarta.persistence.*;
import lombok.*;

// Dernier numéro attribué pour un préfixe et une année (ex. « CTR-2026 »), pour les numéros de contrat et de reçu.
@Entity
@Table(name = "compteur_numero")
@Getter
@NoArgsConstructor
public class Compteur {

    @Id
    @Column(length = 20)
    private String code;

    @Column(nullable = false)
    private int dernierNumero;
}
