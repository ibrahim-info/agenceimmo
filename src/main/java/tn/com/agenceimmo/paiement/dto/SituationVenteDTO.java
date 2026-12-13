package tn.com.agenceimmo.paiement.dto;

import tn.com.agenceimmo.paiement.dto.EcheanceResponseDTO.EncaissementDTO;
import tn.com.agenceimmo.paiement.entity.StatutPaiement;

import java.math.BigDecimal;
import java.util.List;

// Paiement du prix d'une vente : prix convenu, total réglé, reste à payer et paiements reçus
public record SituationVenteDTO(BigDecimal prixConvenu, BigDecimal totalPaye, BigDecimal resteAPayer,
                                StatutPaiement statut, List<EncaissementDTO> paiements) {
}
