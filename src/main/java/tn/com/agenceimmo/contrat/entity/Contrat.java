package tn.com.agenceimmo.contrat.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.bien.entity.TypeOffre;
import tn.com.agenceimmo.commun.entity.EntiteAuditable;
import tn.com.agenceimmo.utilisateur.entity.Agent;
import tn.com.agenceimmo.utilisateur.entity.Client;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Attributs communs aux contrats de vente et de location.
 * Héritage JOINED, comme pour les utilisateurs : une table « contrat » commune,
 * et une table par type qui ne contient que ses propres colonnes, toutes obligatoires si besoin.
 */
@Entity
@Table(name = "contrat", indexes = {
        @Index(columnList = "bien_id, statut"),
        @Index(columnList = "statut"),
        @Index(columnList = "dateSignature")
})
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@Setter
@NoArgsConstructor
public abstract class Contrat extends EntiteAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    // Format CTR-AAAA-NNNNN, généré par ContratService
    @Column(unique = true, nullable = false, updatable = false, length = 14)
    private String numero;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bien_id", nullable = false)
    private Bien bien;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_id", nullable = false)
    private Agent agent;

    // Renseignée à l'activation
    private LocalDate dateSignature;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutContrat statut = StatutContrat.BROUILLON;

    // En TND, calculée par ContratService (RG-K6)
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal commissionAgence;

    @Column(columnDefinition = "TEXT")
    private String observations;

    /** Type de contrat, qui doit correspondre au type d'offre du bien (RG-K2). */
    public abstract TypeOffre getType();
}
