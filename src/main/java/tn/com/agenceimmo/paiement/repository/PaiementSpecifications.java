package tn.com.agenceimmo.paiement.repository;

import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import tn.com.agenceimmo.bien.entity.TypeOffre;
import tn.com.agenceimmo.paiement.dto.EcheanceFiltreDTO;
import tn.com.agenceimmo.paiement.dto.JournalFiltreDTO;
import tn.com.agenceimmo.paiement.entity.Encaissement;
import tn.com.agenceimmo.paiement.entity.PaiementLoyer;
import tn.com.agenceimmo.paiement.entity.StatutPaiement;

import java.util.ArrayList;
import java.util.List;

public final class PaiementSpecifications {

    private PaiementSpecifications() {
    }

    // Échéances de loyer
    public static Specification<PaiementLoyer> echeances(EcheanceFiltreDTO filtre) {
        return (echeance, query, cb) -> {
            List<Predicate> criteres = new ArrayList<>();
            Path<Object> contrat = echeance.get("contratLocation");
            if (filtre.contratId() != null) {
                criteres.add(cb.equal(contrat.get("id"), filtre.contratId()));
            }
            if (filtre.clientId() != null) {
                criteres.add(cb.equal(contrat.get("client").get("id"), filtre.clientId()));
            }
            if (filtre.bienId() != null) {
                criteres.add(cb.equal(contrat.get("bien").get("id"), filtre.bienId()));
            }
            if (filtre.statut() != null) {
                criteres.add(cb.equal(echeance.get("statut"), filtre.statut()));
            }
            if (Boolean.TRUE.equals(filtre.impayes())) {
                criteres.add(echeance.get("statut").in(StatutPaiement.EN_RETARD, StatutPaiement.PARTIEL));
            }
            if (Boolean.TRUE.equals(filtre.nonSoldees())) {
                criteres.add(cb.notEqual(echeance.get("statut"), StatutPaiement.PAYE));
            }
            if (filtre.mois() != null) {
                criteres.add(cb.equal(echeance.get("mois"), filtre.mois()));
            }
            if (filtre.annee() != null) {
                criteres.add(cb.equal(echeance.get("annee"), filtre.annee()));
            }
            if (filtre.du() != null) {
                criteres.add(cb.greaterThanOrEqualTo(echeance.get("dateEcheance"), filtre.du()));
            }
            if (filtre.au() != null) {
                criteres.add(cb.lessThanOrEqualTo(echeance.get("dateEcheance"), filtre.au()));
            }
            return cb.and(criteres.toArray(Predicate[]::new));
        };
    }

    // Paiements reçus (journal)
    public static Specification<Encaissement> journal(JournalFiltreDTO filtre) {
        return (paiement, query, cb) -> {
            List<Predicate> criteres = new ArrayList<>();
            Path<Object> contrat = paiement.get("contrat");
            // Un loyer règle une échéance, un paiement de vente non
            if (filtre.type() == TypeOffre.LOCATION) {
                criteres.add(cb.isNotNull(paiement.get("paiementLoyer")));
            } else if (filtre.type() == TypeOffre.VENTE) {
                criteres.add(cb.isNull(paiement.get("paiementLoyer")));
            }
            if (filtre.contratId() != null) {
                criteres.add(cb.equal(contrat.get("id"), filtre.contratId()));
            }
            if (filtre.clientId() != null) {
                criteres.add(cb.equal(contrat.get("client").get("id"), filtre.clientId()));
            }
            if (filtre.bienId() != null) {
                criteres.add(cb.equal(contrat.get("bien").get("id"), filtre.bienId()));
            }
            if (filtre.numeroRecu() != null && !filtre.numeroRecu().isBlank()) {
                criteres.add(cb.like(cb.lower(paiement.get("numeroRecu")),
                        "%" + filtre.numeroRecu().trim().toLowerCase() + "%"));
            }
            if (filtre.du() != null) {
                criteres.add(cb.greaterThanOrEqualTo(paiement.get("datePaiement"), filtre.du()));
            }
            if (filtre.au() != null) {
                criteres.add(cb.lessThanOrEqualTo(paiement.get("datePaiement"), filtre.au()));
            }
            return cb.and(criteres.toArray(Predicate[]::new));
        };
    }
}
