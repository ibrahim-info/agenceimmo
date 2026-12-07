package tn.com.agenceimmo.contrat.entity;


import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.client.entity.Client;
import tn.com.agenceimmo.proprietaire.entity.Proprietaire;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "contrats")
@Data @NoArgsConstructor @AllArgsConstructor
public class Contrat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String numero;
    private String typeContrat; // Vente ou Location
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private Double montant;
    private String statut;

    @ManyToOne
    @JoinColumn(name = "bien_id", nullable = false)
    private Bien bien;

    @ManyToOne
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne
    @JoinColumn(name = "proprietaire_id", nullable = false)
    private Proprietaire proprietaire;
}

