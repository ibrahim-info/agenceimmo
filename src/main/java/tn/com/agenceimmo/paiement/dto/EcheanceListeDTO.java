package tn.com.agenceimmo.paiement.dto;

import tn.com.agenceimmo.paiement.entity.PaiementLoyer;
import tn.com.agenceimmo.paiement.entity.StatutPaiement;

import java.math.BigDecimal;
import java.time.LocalDate;

// Échéance dans une liste (impayés, prochaines échéances…), avec son contrat, son bien et son locataire
public record EcheanceListeDTO(
        Long id,
        int mois,
        int annee,
        LocalDate dateEcheance,
        BigDecimal montantDu,
        BigDecimal montantPaye,
        BigDecimal resteAPayer,
        StatutPaiement statut,
        boolean enRetard,
        LocalDate datePaiement,
        ContexteContratDTO contrat
) {

    public static EcheanceListeDTO de(PaiementLoyer p) {
        return new EcheanceListeDTO(p.getId(), p.getMois(), p.getAnnee(), p.getDateEcheance(), p.getMontantDu(),
                p.getMontantPaye(), p.getResteAPayer(), p.getStatut(), p.isEnRetard(), p.getDatePaiement(),
                ContexteContratDTO.de(p.getContratLocation()));
    }
}
