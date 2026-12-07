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
        StatutBien statut
) {
}
