package tn.com.agenceimmo.paiement.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.com.agenceimmo.commun.entity.EntiteAuditable;
import tn.com.agenceimmo.contrat.entity.Contrat;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "paiement", indexes = {
        @Index(columnList = "contrat_id"),
        @Index(columnList = "statut"),
        @Index(columnList = "dateEcheance")
})
@Getter
@Setter
@NoArgsConstructor
public class Paiement extends EntiteAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contrat_id", nullable = false)
    private Contrat contrat;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal montant;

    @Column(nullable = false)
    private LocalDate dateEcheance;

    private LocalDate datePaiement;

    @Enumerated(EnumType.STRING)
    private ModePaiement modePaiement;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutPaiement statut = StatutPaiement.EN_ATTENTE;
}
