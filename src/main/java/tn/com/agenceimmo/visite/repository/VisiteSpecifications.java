package tn.com.agenceimmo.visite.repository;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import tn.com.agenceimmo.visite.dto.VisiteFiltreDTO;
import tn.com.agenceimmo.visite.entity.Visite;

import java.util.ArrayList;
import java.util.List;

public final class VisiteSpecifications {

    private VisiteSpecifications() {
    }

    public static Specification<Visite> selon(VisiteFiltreDTO filtre) {
        return (visite, query, cb) -> {
            List<Predicate> criteres = new ArrayList<>();
            if (filtre.agentId() != null) {
                criteres.add(cb.equal(visite.get("agent").get("id"), filtre.agentId()));
            }
            if (filtre.bienId() != null) {
                criteres.add(cb.equal(visite.get("bien").get("id"), filtre.bienId()));
            }
            if (filtre.clientId() != null) {
                criteres.add(cb.equal(visite.get("client").get("id"), filtre.clientId()));
            }
            if (filtre.statut() != null) {
                criteres.add(cb.equal(visite.get("statut"), filtre.statut()));
            }
            if (filtre.debut() != null) {
                criteres.add(cb.greaterThanOrEqualTo(visite.get("dateHeure"), filtre.debut()));
            }
            if (filtre.fin() != null) {
                criteres.add(cb.lessThanOrEqualTo(visite.get("dateHeure"), filtre.fin()));
            }
            return cb.and(criteres.toArray(Predicate[]::new));
        };
    }
}
