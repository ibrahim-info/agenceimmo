package tn.com.agenceimmo.paiement.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.com.agenceimmo.commun.entity.EntiteAuditable;
import tn.com.agenceimmo.contrat.entity.Contrat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Paiement reçu par l'agence, total ou partiel, avec son reçu (RG-L6) :
 * - loyer : rattaché au contrat de location et à l'échéance réglée (paiementLoyer) ;
 * - vente : rattaché au contrat de vente seul (paiementLoyer vide), cumulé jusqu'au prix convenu.
 * Le contrat est renseigné dans les deux cas : le journal, les reçus et l'export se lisent sur une seule table.
 */
@Entity
@Table(name = "encaissement", indexes = @Index(columnList = "datePaiement"))
@Getter
@Setter
@NoArgsConstructor
public class Encaissement extends EntiteAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contrat_id", nullable = false, updatable = false)
    private Contrat contrat;

    // Échéance réglée : uniquement pour un loyer
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "paiement_loyer_id", updatable = false)
    private PaiementLoyer paiementLoyer;

    // Format REC-AAAA-NNNNN
    // Toujours généré par l'application, mais facultatif dans le modèle de données
    @Column(unique = true, updatable = false, length = 14)
    private String numeroRecu;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal montant;

    @Column(nullable = false)
    private LocalDate datePaiement;

    // Espèces, virement ou chèque, pour un loyer comme pour une vente
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ModePaiementLoyer modePaiement;

    @Column(length = 500)
    private String observation;

    // RG-L7 : dernière correction faite par un administrateur, avec son motif
    private LocalDateTime dateCorrection;

    @Column(length = 500)
    private String motifCorrection;

    public boolean isLoyer() {
        return paiementLoyer != null;
    }
}
