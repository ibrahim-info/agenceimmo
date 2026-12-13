package tn.com.agenceimmo.paiement.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.com.agenceimmo.commun.entity.EntiteAuditable;
import tn.com.agenceimmo.contrat.entity.ContratLocation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Échéance mensuelle d'un contrat de location (RG-L1, RG-L2).
 * Chaque règlement, même partiel, est un Encaissement avec son propre reçu (RG-L4, RG-L6) ;
 * montantPaye est leur total.
 */
@Entity
@Table(name = "paiement_loyer",
        uniqueConstraints = @UniqueConstraint(columnNames = {"contrat_location_id", "mois", "annee"}),
                // (statut, échéance) : impayés et échéances proches ; échéance seule : échéancier par période
        indexes = {@Index(columnList = "statut, dateEcheance"), @Index(columnList = "dateEcheance")})
@Getter
@Setter
@NoArgsConstructor
public class PaiementLoyer extends EntiteAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contrat_location_id", nullable = false)
    private ContratLocation contratLocation;

    @Column(nullable = false)
    private int mois;

    @Column(nullable = false)
    private int annee;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal montantDu;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal montantPaye = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDate dateEcheance;

    // Date du dernier encaissement
    private LocalDate datePaiement;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutPaiement statut = StatutPaiement.EN_ATTENTE;

    @OneToMany(mappedBy = "paiementLoyer", cascade = CascadeType.PERSIST)
    @OrderBy("datePaiement, id")
    private List<Encaissement> encaissements = new ArrayList<>();

    public BigDecimal getResteAPayer() {
        return montantDu.subtract(montantPaye);
    }

    /** Échéance dépassée et non soldée, même si la tâche nocturne n'est pas encore passée. */
    public boolean isEnRetard() {
        return statut != StatutPaiement.PAYE && dateEcheance.isBefore(LocalDate.now());
    }

    /**
     * Seule règle de calcul du statut, appliquée après chaque création, encaissement ou correction :
     * soldée → PAYE ; date dépassée → EN_RETARD (RG-L3) ; en partie réglée → PARTIEL (RG-L4) ; sinon EN_ATTENTE.
     * La tâche nocturne applique la même règle aux échéances dont la date vient de passer.
     */
    public void actualiserStatut(LocalDate aujourdhui) {
        if (getResteAPayer().signum() == 0) {
            statut = StatutPaiement.PAYE;
        } else if (dateEcheance.isBefore(aujourdhui)) {
            statut = StatutPaiement.EN_RETARD;
        } else {
            statut = montantPaye.signum() > 0 ? StatutPaiement.PARTIEL : StatutPaiement.EN_ATTENTE;
        }
    }
}
