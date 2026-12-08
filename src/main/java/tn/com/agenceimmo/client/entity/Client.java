package tn.com.agenceimmo.client.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.com.agenceimmo.utilisateur.entity.Utilisateur;

@Entity
@Table(name = "clients")
@Data @NoArgsConstructor @AllArgsConstructor
public class Client extends Utilisateur{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Liaison avec le compte utilisateur pour la connexion
    @OneToOne
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    private String adresse;

    public void setRole() {
        setRole();
    }

    public void setMotDePasse() {
        setMotDePasse();
    }
}

