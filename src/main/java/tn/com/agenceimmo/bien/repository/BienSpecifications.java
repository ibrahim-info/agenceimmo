package tn.com.agenceimmo.bien.repository;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import tn.com.agenceimmo.bien.dto.BienFiltreDTO;
import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.bien.entity.TypeBien;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class BienSpecifications {

    private BienSpecifications() {
    }

    public static Specification<Bien> selon(BienFiltreDTO filtre) {
        return (bien, query, cb) -> {
            List<Predicate> criteres = new ArrayList<>();
            // Seul le montant correspondant au type d'offre est renseigné
            Expression<BigDecimal> prix = cb.coalesce(bien.get("prixVente"), bien.get("loyerMensuel"));

            if (filtre.ville() != null && !filtre.ville().isBlank()) {
                criteres.add(cb.equal(cb.lower(bien.get("ville")), filtre.ville().trim().toLowerCase()));
            }
            if (filtre.type() != null) {
                criteres.add(cb.equal(bien.get("typeBien"), filtre.type()));
            }
            if (filtre.offre() != null) {
                criteres.add(cb.equal(bien.get("typeOffre"), filtre.offre()));
            }
            if (filtre.prixMin() != null) {
                criteres.add(cb.greaterThanOrEqualTo(prix, filtre.prixMin()));
            }
            if (filtre.prixMax() != null) {
                criteres.add(cb.lessThanOrEqualTo(prix, filtre.prixMax()));
            }
            if (filtre.surfaceMin() != null) {
                criteres.add(cb.greaterThanOrEqualTo(bien.get("superficie"), filtre.surfaceMin()));
            }
            if (filtre.pieces() != null) {
                criteres.add(cb.equal(bien.get("nombrePieces"), filtre.pieces()));
            }
            if (Boolean.TRUE.equals(filtre.professionnel())) {
                criteres.add(bien.get("typeBien").in(TypeBien.BUREAU, TypeBien.LOCAL_COMMERCIAL));
            }
            if (Boolean.TRUE.equals(filtre.opportunite())) {
                criteres.add(cb.isTrue(bien.get("opportunite")));
            }
            if (Boolean.TRUE.equals(filtre.prestige())) {
                criteres.add(cb.isTrue(bien.get("prestige")));
            }
            if (filtre.reference() != null && !filtre.reference().isBlank()) {
                criteres.add(cb.equal(cb.upper(bien.get("reference")), filtre.reference().trim().toUpperCase()));
            }
            if (filtre.statut() != null) {
                criteres.add(cb.equal(bien.get("statut"), filtre.statut()));
            }
            return cb.and(criteres.toArray(Predicate[]::new));
        };
    }
}
