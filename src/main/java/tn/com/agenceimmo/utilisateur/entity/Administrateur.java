package tn.com.agenceimmo.utilisateur.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Table(name = "administrateur")
@Getter
@Setter
@NoArgsConstructor
public class Administrateur extends Utilisateur {
    private int numeroAdmin;
}

