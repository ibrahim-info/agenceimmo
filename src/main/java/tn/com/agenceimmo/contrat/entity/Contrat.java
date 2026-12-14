package tn.com.agenceimmo.contrat.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.bien.entity.StatutBien;
import tn.com.agenceimmo.bien.entity.TypeOffre;
import tn.com.agenceimmo.commun.entity.EntiteAuditable;
import tn.com.agenceimmo.utilisateur.entity.Agent;
import tn.com.agenceimmo.utilisateur.entity.Client;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "contrat", indexes = {
        @Index(columnList = "bien_id"),
        @Index(columnList = "client_id"),
        @Index(columnList = "statut")
})
@Getter
@Setter
@NoArgsConstructor
public class Contrat extends EntiteAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bien_id", nullable = false)
    private Bien bien;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_id", nullable = false)
    private Agent agent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeOffre typeOffre;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal montant;

    @Column(nullable = false)
    private LocalDate dateDebut;

    private LocalDate dateFin;

    private LocalDate dateSignature;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutContrat statut = StatutContrat.BROUILLON;

    @Enumerated(EnumType.STRING)
    private StatutBien statutBienAvantSignature;

    @Column(columnDefinition = "TEXT")
    private String notes;
}
