package tn.com.agenceimmo.paiement.dto;

import tn.com.agenceimmo.paiement.entity.StatutPaiement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Indicateurs de la page Paiements sur une période (section 13 du cahier des charges) :
 * - loyersDus / loyersPayes : échéances dont la date tombe dans la période, et ce qui en a été réglé ;
 * - tauxRecouvrement : loyersPayes / loyersDus en pourcentage (null sans échéance) ;
 * - encaisseLoyers / encaisseVentes : sommes reçues pendant la période (date du paiement) ;
 * - nombreImpayes / montantImpayes : échéances EN_RETARD ou PARTIEL à ce jour, toutes périodes confondues ;
 * - echeancesParStatut : échéances de la période (date d'échéance) groupées par statut actuel ;
 * - recouvrementParMois : loyersDus / loyersPayes / taux, mois par mois selon la date d'échéance
 *   (même définition que tauxRecouvrement ; taux null pour un mois sans échéance).
 */
public record StatistiquesPaiementsDTO(
        LocalDate du,
        LocalDate au,
        BigDecimal loyersDus,
        BigDecimal loyersPayes,
        BigDecimal tauxRecouvrement,
        BigDecimal encaisseLoyers,
        BigDecimal encaisseVentes,
        long nombreImpayes,
        BigDecimal montantImpayes,
        List<Mois> parMois,
        List<Proprietaire> loyersParProprietaire,
        List<EcheancesStatut> echeancesParStatut,
        List<Recouvrement> recouvrementParMois
) {

    public record EcheancesStatut(StatutPaiement statut, long nombre, BigDecimal montantDu, BigDecimal montantPaye) {
    }

    public record Recouvrement(int annee, int mois, BigDecimal loyersDus, BigDecimal loyersPayes, BigDecimal taux) {
    }

    public record Mois(int annee, int mois, BigDecimal loyers, BigDecimal ventes) {
    }

    public record Proprietaire(Long id, String nomComplet, BigDecimal montant) {
    }
}
