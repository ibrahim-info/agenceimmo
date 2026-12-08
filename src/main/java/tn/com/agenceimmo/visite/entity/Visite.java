package tn.com.agenceimmo.visite.entity;

import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.client.entity.Client;
import jakarta.persistence.*;
import lombok.*;
import tn.com.agenceimmo.utilisateur.entity.Agent;

import java.time.LocalDateTime;

@Entity
@Table(name = "visites")
@Data @NoArgsConstructor @AllArgsConstructor
public class Visite {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime dateHeure;
    private String commentaire;
    private String statut;

    @ManyToOne
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne
    @JoinColumn(name = "bien_id", nullable = false)
    private Bien bien;

    @ManyToOne
    @JoinColumn(name = "agent_id")
    private Agent agent;

}

