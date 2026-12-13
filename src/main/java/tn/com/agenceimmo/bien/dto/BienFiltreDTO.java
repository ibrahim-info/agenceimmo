package tn.com.agenceimmo.bien.dto;

import tn.com.agenceimmo.bien.entity.*;

import java.math.BigDecimal;

// Critères de recherche, tous facultatifs et combinables.
public record BienFiltreDTO(
        String ville,
        TypeBien type,
        TypeOffre offre,
        BigDecimal prixMin,
        BigDecimal prixMax,
        BigDecimal surfaceMin,
        Integer pieces,
        StatutBien statut,
        // Bureaux et locaux commerciaux
        Boolean professionnel,
        Boolean opportunite,
        Boolean prestige,
        String reference
) {

    // Même recherche, limitée à un statut
    public BienFiltreDTO avecStatut(StatutBien nouveauStatut) {
        return new BienFiltreDTO(ville, type, offre, prixMin, prixMax, surfaceMin, pieces, nouveauStatut,
                professionnel, opportunite, prestige, reference);
    }
}
