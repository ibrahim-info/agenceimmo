package tn.com.agenceimmo.paiement.entity;

import tn.com.agenceimmo.contrat.entity.Contrat;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "paiements")
@Data @NoArgsConstructor @AllArgsConstructor
public class Paiement
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Double montant;
    private LocalDate datePaiement;
    private String modePaiement;
    private String statut;

    @ManyToOne
    @JoinColumn(name = "contrat_id", nullable = false)
    private Contrat contrat;
}

