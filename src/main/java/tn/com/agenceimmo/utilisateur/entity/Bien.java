package tn.com.agenceimmo.utilisateur.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "biens")
@Data @NoArgsConstructor @AllArgsConstructor
public class Bien {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String reference;
    private String titre;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String typeBien;    // Maison, appartement, Terrain
    private String typeOffre;   // Vente ou Location
    private Double prix;
    private Double superficie;
    private String adresse;
    private String ville;
    private String statut;  // Disponible, Reservé, Vendu, Loué
    private String photo;


    @ManyToOne
    @JoinColumn(name = "proprietaire_id", nullable = false)
    private Proprietaire proprietaire;
}

