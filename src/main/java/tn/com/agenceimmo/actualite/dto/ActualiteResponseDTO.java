package tn.com.agenceimmo.actualite.dto;

import tn.com.agenceimmo.actualite.entity.Actualite;
import tn.com.agenceimmo.actualite.entity.TypeActualite;

import java.time.LocalDate;

public record ActualiteResponseDTO(Long id, TypeActualite type, String titre, String texte, LocalDate dateDebut,
                                   LocalDate dateFin, String lieu, String infosPratiques, boolean publiee,
                                   boolean passee) {

    public static ActualiteResponseDTO de(Actualite a) {
        return new ActualiteResponseDTO(a.getId(), a.getType(), a.getTitre(), a.getTexte(), a.getDateDebut(),
                a.getDateFin(), a.getLieu(), a.getInfosPratiques(), a.isPubliee(), a.isPassee());
    }
}
