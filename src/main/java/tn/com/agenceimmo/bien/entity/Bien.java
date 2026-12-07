package tn.com.agenceimmo.bien.entity;

import tn.com.agenceimmo.proprietaire.entity.Proprietaire;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;
import tn.com.agenceimmo.commun.entity.EntiteAuditable;
import tn.com.agenceimmo.proprietaire.entity.Proprietaire;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "biens")
@Data @NoArgsConstructor @AllArgsConstructor
public class Bien {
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

    @Column(unique = true)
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

    // En m²
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal superficie;

    private Integer nombrePieces;

    private Integer nombreChambres;

    private Integer etage;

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

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proprietaire_id", nullable = false)
    private Proprietaire proprietaire;
}
