package tn.com.agenceimmo.visite.dto;

import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.utilisateur.entity.Utilisateur;
import tn.com.agenceimmo.visite.entity.StatutVisite;
import tn.com.agenceimmo.visite.entity.Visite;

import java.time.LocalDateTime;

public record VisiteResponseDTO(
        Long id,
        BienResume bien,
        PersonneResume client,
        PersonneResume agent,
        LocalDateTime dateHeure,
        int dureeMinutes,
        LocalDateTime dateHeureFin,
        StatutVisite statut,
        String commentaire,
        Boolean interesse,
        String motifAnnulation
) {

    public record BienResume(Long id, String reference, String titre) {
    }

    public record PersonneResume(Long id, String nomComplet) {
    }

    public static VisiteResponseDTO de(Visite visite) {
        Bien bien = visite.getBien();
        return new VisiteResponseDTO(visite.getId(),
                new BienResume(bien.getId(), bien.getReference(), bien.getTitre()),
                personne(visite.getClient()), personne(visite.getAgent()),
                visite.getDateHeure(), visite.getDureeMinutes(), visite.getDateHeureFin(), visite.getStatut(),
                visite.getCommentaire(), visite.getInteresse(), visite.getMotifAnnulation());
    }

    public static String nomComplet(Utilisateur u) {
        return (u.getPrenom() == null ? "" : u.getPrenom() + " ") + (u.getNom() == null ? "" : u.getNom());
    }

    private static PersonneResume personne(Utilisateur u) {
        return new PersonneResume(u.getId(), nomComplet(u).trim());
    }
}
