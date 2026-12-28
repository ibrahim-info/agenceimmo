package tn.com.agenceimmo.bien.dto;

import tn.com.agenceimmo.bien.entity.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Version publique d'un bien : sans propriétaire ni adresse exacte.
public record CatalogueBienDTO(Long id, String reference, TypeBien typeBien, TypeOffre typeOffre, String titre,
                               String description, String ville, String codePostal,
                               String emplacement, BigDecimal superficie,
                               Integer nombrePieces, Integer nombreChambres, Integer etage,
                               Integer nombreSallesBain, List<Equipement> equipements, boolean opportunite,
                               boolean prestige, BigDecimal prixVente,
                               BigDecimal loyerMensuel, LocalDate dateMiseEnLigne, List<String> photos) {

    public static CatalogueBienDTO de(Bien b) {
        return new CatalogueBienDTO(b.getId(), b.getReference(), b.getTypeBien(), b.getTypeOffre(), b.getTitre(),
                b.getDescription(), b.getVille(), b.getCodePostal(), b.getEmplacement(), b.getSuperficie(), b.getNombrePieces(),
                b.getNombreChambres(), b.getEtage(), b.getNombreSallesBain(), b.getEquipements().stream().sorted().toList(),
                b.isOpportunite(), b.isPrestige(), b.getPrixVente(), b.getLoyerMensuel(), b.getDateMiseEnLigne(),
                List.copyOf(b.getPhotos()));
    }
}
