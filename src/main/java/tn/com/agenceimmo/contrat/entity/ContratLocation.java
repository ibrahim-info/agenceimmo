package tn.com.agenceimmo.contrat.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.com.agenceimmo.bien.entity.TypeOffre;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "contrat_location", indexes = @Index(columnList = "dateFin"))
@Getter
@Setter
@NoArgsConstructor
public class ContratLocation extends Contrat {

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal loyerMensuel;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal caution = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDate dateDebut;

    @Column(nullable = false)
    private LocalDate dateFin;

    // Calculée à partir des dates : un mois commencé compte pour un mois
    @Column(nullable = false)
    private int dureeMois;

    // Jour du mois où le loyer est dû, de 1 à 28
    @Column(nullable = false)
    private int jourEcheance;

    // Renseignés à la résiliation (RG-K9)
    private LocalDate dateResiliation;

    @Column(length = 500)
    private String motifResiliation;

    @Override
    public TypeOffre getType() {
        return TypeOffre.LOCATION;
    }
}
