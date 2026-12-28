package tn.com.agenceimmo.bien.dto;

import tn.com.agenceimmo.bien.entity.*;
import tn.com.agenceimmo.proprietaire.entity.Proprietaire;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record BienResponseDTO(
        Long id,
        String reference,
        TypeBien typeBien,
        TypeOffre typeOffre,
        String titre,
        String description,
        String adresse,
        String ville,
        String codePostal,
        String emplacement,
        BigDecimal superficie,
        Integer nombrePieces,
        Integer nombreChambres,
        Integer etage,
        Integer nombreSallesBain,
        List<Equipement> equipements,
        boolean opportunite,
        boolean prestige,
        BigDecimal prixVente,
        BigDecimal loyerMensuel,
        StatutBien statut,
        List<StatutBien> transitionsPossibles,
        boolean visitable,
        boolean contractualisable,
        LocalDate dateMiseEnLigne,
        List<String> photos,
        ProprietaireResume proprietaire
) {

    public record ProprietaireResume(Long id, String nomComplet) {
    }

    public static BienResponseDTO de(Bien bien) {
        Proprietaire proprietaire = bien.getProprietaire();
        StatutBien statut = bien.getStatut();
        return new BienResponseDTO(bien.getId(), bien.getReference(), bien.getTypeBien(), bien.getTypeOffre(),
                bien.getTitre(), bien.getDescription(), bien.getAdresse(), bien.getVille(), bien.getCodePostal(),
                bien.getEmplacement(),
                bien.getSuperficie(), bien.getNombrePieces(), bien.getNombreChambres(), bien.getEtage(),
                bien.getNombreSallesBain(), bien.getEquipements().stream().sorted().toList(), bien.isOpportunite(), bien.isPrestige(),
                bien.getPrixVente(), bien.getLoyerMensuel(), statut, statut.transitionsManuelles(),
                statut.estVisitable(), statut.estContractualisable(), bien.getDateMiseEnLigne(),
                List.copyOf(bien.getPhotos()),
                new ProprietaireResume(proprietaire.getId(), proprietaire.getNomComplet()));
    }
}
