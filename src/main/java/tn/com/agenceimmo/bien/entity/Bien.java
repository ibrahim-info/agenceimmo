package tn.com.agenceimmo.bien.entity;

import tn.com.agenceimmo.proprietaire.entity.Proprietaire;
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

    private String typeBien;
    private String typeOffre;
    private Double prix;
    private Double superficie;
    private String adresse;
    private String ville;
    private String statut;
    private String photo;

    @ManyToOne
    @JoinColumn(name = "proprietaire_id", nullable = false)
    private Proprietaire proprietaire;
}

