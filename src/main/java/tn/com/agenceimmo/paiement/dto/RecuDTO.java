package tn.com.agenceimmo.paiement.dto;

import java.math.BigDecimal;

/**
 * Reçu d'un paiement (RG-L6) : le paiement et la situation actuelle de ce qu'il règle.
 * Loyer : montant dû de l'échéance ; vente : prix convenu du contrat.
 */
public record RecuDTO(PaiementDTO paiement, BigDecimal montantTotal, BigDecimal totalPaye, BigDecimal resteAPayer,
                      String agent) {
}
