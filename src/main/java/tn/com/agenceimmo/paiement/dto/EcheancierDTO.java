package tn.com.agenceimmo.paiement.dto;

import java.math.BigDecimal;
import java.util.List;

// Échéances d'un contrat de location et totaux (le reste à payer est la somme des restes de chaque échéance).
public record EcheancierDTO(BigDecimal totalDu, BigDecimal totalPaye, BigDecimal resteAPayer,
                            List<EcheanceResponseDTO> echeances) {

    public static EcheancierDTO de(List<EcheanceResponseDTO> echeances) {
        BigDecimal du = echeances.stream().map(EcheanceResponseDTO::montantDu).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal paye = echeances.stream().map(EcheanceResponseDTO::montantPaye)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new EcheancierDTO(du, paye, du.subtract(paye), echeances);
    }
}
