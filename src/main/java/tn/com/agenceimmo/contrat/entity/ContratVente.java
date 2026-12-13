package tn.com.agenceimmo.contrat.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.com.agenceimmo.bien.entity.TypeOffre;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "contrat_vente")
@Getter
@Setter
@NoArgsConstructor
public class ContratVente extends Contrat {

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal prixConvenu;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ModePaiementVente modePaiement;

    // Transfert de propriété, postérieur à la signature
    private LocalDate dateTransfert;

    @Override
    public TypeOffre getType() {
        return TypeOffre.VENTE;
    }
}
