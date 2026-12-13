package tn.com.agenceimmo.paiement.dto;

import tn.com.agenceimmo.paiement.entity.PaiementLoyer;

// Détail d'une échéance : ses règlements et son contrat
public record EcheanceDetailDTO(EcheanceResponseDTO echeance, ContexteContratDTO contrat) {

    public static EcheanceDetailDTO de(PaiementLoyer p) {
        return new EcheanceDetailDTO(EcheanceResponseDTO.de(p), ContexteContratDTO.de(p.getContratLocation()));
    }
}
