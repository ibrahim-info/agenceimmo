package tn.com.agenceimmo.utilisateur.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Table(name = "client")
@Getter
@Setter
@NoArgsConstructor
public class Client extends Utilisateur {

    // Carte d'identité nationale : 8 chiffres, unique. Vide seulement pour un compte créé avant son ajout.
    @Column(unique = true, length = 8)
    private String cin;
}