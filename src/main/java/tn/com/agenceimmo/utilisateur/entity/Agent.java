package tn.com.agenceimmo.utilisateur.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "agent")
@Getter
@Setter
@NoArgsConstructor
public class Agent extends Utilisateur {
    private String matricule;

    // Obligatoire pour un agent (vérifié par UtilisateurService) ; vide seulement pour un compte créé avant son ajout
    private LocalDate dateEmbauche;
}