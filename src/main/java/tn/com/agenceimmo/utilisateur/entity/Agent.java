package tn.com.agenceimmo.utilisateur.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Table(name = "agent")
@Getter
@Setter
@NoArgsConstructor
public class Agent extends Utilisateur {
    private String matricule;

}