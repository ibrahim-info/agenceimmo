package tn.com.agenceimmo.actualite.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.com.agenceimmo.commun.entity.EntiteAuditable;

import java.time.LocalDate;

// Actualité ou événement de l'agence, rédigé par le personnel et affiché sur la page d'accueil.
@Entity
@Table(name = "actualite")
@Getter
@Setter
@NoArgsConstructor
public class Actualite extends EntiteAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeActualite type;

    @Column(nullable = false, length = 150)
    private String titre;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String texte;

    // Date, lieu et informations pratiques : événements seulement. dateFin vide : un seul jour.
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private String lieu;
    private String infosPratiques;

    // Faux : brouillon, visible seulement dans l'espace pro
    @Column(nullable = false)
    private boolean publiee;

    /** Événement dont le dernier jour est passé : il n'est plus affiché sur le site. */
    public boolean isPassee() {
        LocalDate dernierJour = dateFin != null ? dateFin : dateDebut;
        return dernierJour != null && dernierJour.isBefore(LocalDate.now());
    }
}
