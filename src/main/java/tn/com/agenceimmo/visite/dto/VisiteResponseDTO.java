package tn.com.agenceimmo.visite.dto;

import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.bien.entity.StatutBien;
import tn.com.agenceimmo.utilisateur.entity.Utilisateur;
import tn.com.agenceimmo.visite.entity.StatutVisite;
import tn.com.agenceimmo.visite.entity.Visite;

import java.time.LocalDateTime;

public record VisiteResponseDTO(
        Long id,
        BienResume bien,
        Personne client,
        // null tant qu'une demande n'est pas confirmée
        Personne agent,
        LocalDateTime dateHeure,
        int dureeMinutes,
        LocalDateTime dateHeureFin,
        StatutVisite statut,
        boolean demandeeParClient,
        String messageClient,
        // Compte rendu interne de l'agent : null dans la vue du client
        String commentaire,
        Boolean interesse,
        String motifAnnulation,
        boolean annuleeParClient,
        String motifRefus,
        LocalDateTime dateCreation
) {

    public record BienResume(Long id, String reference, String titre, String ville, StatutBien statut) {
    }

    public record Personne(Long id, String nomComplet, String email, String telephone) {
    }

    // Back-office
    public static VisiteResponseDTO de(Visite visite) {
        return creer(visite, visite.getCommentaire(), visite.getInteresse());
    }

    // Espace client : sans le compte rendu de l'agent ni son avis sur l'intérêt du client
    public static VisiteResponseDTO pourClient(Visite visite) {
        return creer(visite, null, null);
    }

    public static String nomComplet(Utilisateur u) {
        return ((u.getPrenom() == null ? "" : u.getPrenom() + " ") + (u.getNom() == null ? "" : u.getNom())).trim();
    }

    private static VisiteResponseDTO creer(Visite visite, String commentaire, Boolean interesse) {
        Bien bien = visite.getBien();
        return new VisiteResponseDTO(visite.getId(),
                new BienResume(bien.getId(), bien.getReference(), bien.getTitre(), bien.getVille(), bien.getStatut()),
                personne(visite.getClient()), personne(visite.getAgent()),
                visite.getDateHeure(), visite.getDureeMinutes(), visite.getDateHeureFin(), visite.getStatut(),
                visite.isDemandeeParClient(), visite.getMessageClient(), commentaire, interesse,
                visite.getMotifAnnulation(), visite.isAnnuleeParClient(), visite.getMotifRefus(),
                visite.getDateCreation());
    }

    private static Personne personne(Utilisateur u) {
        return u == null ? null : new Personne(u.getId(), nomComplet(u), u.getEmail(), u.getTelephone());
    }
}
