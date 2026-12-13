package tn.com.agenceimmo.utilisateur.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

// Direction de l'agence : consulte tout l'espace pro, sans rien modifier (matrice des droits du cahier, 3.6)
@Entity
@Table(name = "directeur")
@Getter
@Setter
@NoArgsConstructor
public class Directeur extends Utilisateur {
}
