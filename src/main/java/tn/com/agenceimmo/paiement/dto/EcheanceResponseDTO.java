package tn.com.agenceimmo.paiement.dto;

import tn.com.agenceimmo.paiement.entity.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record EcheanceResponseDTO(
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
        List<EncaissementDTO> encaissements
) {

    // Un paiement reçu (loyer ou vente), tel qu'il apparaît dans un échéancier ou dans les paiements d'une vente
    public record EncaissementDTO(Long id, String numeroRecu, BigDecimal montant, LocalDate datePaiement,
                                  ModePaiementLoyer modePaiement, String observation,
                                  LocalDateTime dateCorrection, String motifCorrection) {

        public static EncaissementDTO de(Encaissement e) {
            return new EncaissementDTO(e.getId(), e.getNumeroRecu(), e.getMontant(), e.getDatePaiement(),
                    e.getModePaiement(), e.getObservation(), e.getDateCorrection(), e.getMotifCorrection());
        }
    }

    public static EcheanceResponseDTO de(PaiementLoyer p) {
        return new EcheanceResponseDTO(p.getId(), p.getMois(), p.getAnnee(), p.getDateEcheance(), p.getMontantDu(),
                p.getMontantPaye(), p.getResteAPayer(), p.getStatut(), p.isEnRetard(), p.getDatePaiement(),
                p.getEncaissements().stream().map(EncaissementDTO::de).toList());
    }
}
