package tn.com.agenceimmo.bien.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;
import tn.com.agenceimmo.commun.entity.EntiteAuditable;
import tn.com.agenceimmo.proprietaire.entity.Proprietaire;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "bien", indexes = {
        @Index(columnList = "ville"),
        @Index(columnList = "statut"),
        @Index(columnList = "typeOffre"),
        @Index(columnList = "prixVente"),
        @Index(columnList = "loyerMensuel")
})
@Getter
@Setter
@NoArgsConstructor
public class Bien extends EntiteAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    // Format BIEN-AAAA-NNNN, générée par BienService
    @Column(unique = true, nullable = false, updatable = false, length = 14)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeBien typeBien;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeOffre typeOffre;

    @Column(nullable = false, length = 150)
    private String titre;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String adresse;

    @Column(nullable = false)
    private String ville;

    @Column(length = 4)
    private String codePostal;

    // Centre de la carte publique : quartier ou « latitude,longitude » ; vide, la carte montre la ville
    private String emplacement;

    // En m²
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal superficie;

    private Integer nombrePieces;

    private Integer nombreChambres;

    private Integer etage;

    private Integer nombreSallesBain;

    // Montants en TND (3 décimales pour les millimes)
    @Column(precision = 12, scale = 3)
    private BigDecimal prixVente;

    @Column(precision = 12, scale = 3)
    private BigDecimal loyerMensuel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutBien statut = StatutBien.DISPONIBLE;

    @Column(nullable = false)
    private LocalDate dateMiseEnLigne = LocalDate.now();

    @ElementCollection
    @CollectionTable(name = "bien_photo", joinColumns = @JoinColumn(name = "bien_id"))
    @OrderColumn(name = "ordre")
    @Column(name = "url", nullable = false, length = 500)
    @BatchSize(size = 50)
    private List<String> photos = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "bien_equipement", joinColumns = @JoinColumn(name = "bien_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "equipement", nullable = false, length = 30)
    @BatchSize(size = 50)
    private Set<Equipement> equipements = EnumSet.noneOf(Equipement.class);

    // Mises en avant choisies par l'agence (sections de la page d'accueil)
    @Column(nullable = false)
    private boolean opportunite;

    @Column(nullable = false)
    private boolean prestige;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proprietaire_id", nullable = false)
    private Proprietaire proprietaire;
}
