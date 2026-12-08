package tn.com.agenceimmo.visite.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.commun.entity.EntiteAuditable;
import tn.com.agenceimmo.utilisateur.entity.Agent;
import tn.com.agenceimmo.utilisateur.entity.Client;

import java.time.LocalDateTime;

// Index recommandés (section 9.4) : détection des conflits et planning
@Entity
@Table(name = "visite", indexes = {
        @Index(columnList = "bien_id, dateHeure"),
        @Index(columnList = "agent_id, dateHeure")
})
@Getter
@Setter
@NoArgsConstructor
public class Visite extends EntiteAuditable {

    public static final int DUREE_PAR_DEFAUT = 45;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bien_id", nullable = false)
    private Bien bien;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_id", nullable = false)
    private Agent agent;

    @Column(nullable = false)
    private LocalDateTime dateHeure;

    // Entre 15 et 180 minutes (vérifié dans les DTO)
    @Column(nullable = false)
    private int dureeMinutes = DUREE_PAR_DEFAUT;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutVisite statut = StatutVisite.PLANIFIEE;

    // Compte rendu de l'agent, modifiable à tout moment
    @Column(columnDefinition = "TEXT")
    private String commentaire;

    // Renseigné à la clôture
    private Boolean interesse;

    private String motifAnnulation;

    public LocalDateTime getDateHeureFin() {
        return dateHeure.plusMinutes(dureeMinutes);
    }
}
