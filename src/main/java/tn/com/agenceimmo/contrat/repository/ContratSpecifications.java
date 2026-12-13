package tn.com.agenceimmo.contrat.repository;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import tn.com.agenceimmo.bien.entity.TypeOffre;
import tn.com.agenceimmo.contrat.dto.ContratFiltreDTO;
import tn.com.agenceimmo.contrat.entity.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class ContratSpecifications {

    // Une location qui se termine dans ce délai est signalée à l'agent (alerte de renouvellement)
    public static final int JOURS_ALERTE_FIN = 30;

    private ContratSpecifications() {
    }

    public static Specification<Contrat> selon(ContratFiltreDTO filtre) {
        return (contrat, query, cb) -> {
            List<Predicate> criteres = new ArrayList<>();

            if (filtre.numero() != null && !filtre.numero().isBlank()) {
                criteres.add(cb.like(cb.lower(contrat.get("numero")),
                        "%" + filtre.numero().trim().toLowerCase() + "%"));
            }
            if (filtre.type() != null) {
                criteres.add(cb.equal(contrat.type(),
                        filtre.type() == TypeOffre.VENTE ? ContratVente.class : ContratLocation.class));
            }
            if (filtre.statut() != null) {
                criteres.add(cb.equal(contrat.get("statut"), filtre.statut()));
            }
            if (filtre.bienId() != null) {
                criteres.add(cb.equal(contrat.get("bien").get("id"), filtre.bienId()));
            }
            if (filtre.clientId() != null) {
                criteres.add(cb.equal(contrat.get("client").get("id"), filtre.clientId()));
            }
            if (filtre.agentId() != null) {
                criteres.add(cb.equal(contrat.get("agent").get("id"), filtre.agentId()));
            }
            // Période de signature
            if (filtre.du() != null) {
                criteres.add(cb.greaterThanOrEqualTo(contrat.get("dateSignature"), filtre.du()));
            }
            if (filtre.au() != null) {
                criteres.add(cb.lessThanOrEqualTo(contrat.get("dateSignature"), filtre.au()));
            }
            // Locations actives se terminant dans les 30 prochains jours
            if (Boolean.TRUE.equals(filtre.finProche())) {
                var location = cb.treat(contrat, ContratLocation.class);
                LocalDate aujourdHui = LocalDate.now();
                criteres.add(cb.equal(contrat.get("statut"), StatutContrat.ACTIF));
                criteres.add(cb.between(location.get("dateFin"), aujourdHui, aujourdHui.plusDays(JOURS_ALERTE_FIN)));
            }
            return cb.and(criteres.toArray(Predicate[]::new));
        };
    }
}
