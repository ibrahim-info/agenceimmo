package tn.com.agenceimmo.contrat.dto;

import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.bien.entity.StatutBien;
import tn.com.agenceimmo.bien.entity.TypeOffre;
import tn.com.agenceimmo.contrat.entity.*;
import tn.com.agenceimmo.utilisateur.entity.Utilisateur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// Les champs propres à l'autre type de contrat valent null.
public record ContratResponseDTO(
        Long id,
        String numero,
        TypeOffre type,
        StatutContrat statut,
        BienResume bien,
        Personne proprietaire,
        Personne client,
        Personne agent,
        LocalDate dateSignature,
        BigDecimal commissionAgence,
        String observations,
        // Vente
        BigDecimal prixConvenu,
        ModePaiementVente modePaiement,
        LocalDate dateTransfert,
        // Location
        BigDecimal loyerMensuel,
        BigDecimal caution,
        LocalDate dateDebut,
        LocalDate dateFin,
        Integer dureeMois,
        Integer jourEcheance,
        LocalDate dateResiliation,
        String motifResiliation,
        LocalDateTime dateCreation
) {

    public record BienResume(Long id, String reference, String titre, String ville, StatutBien statut) {
    }

    public record Personne(Long id, String nomComplet, String email, String telephone) {
    }

    public static ContratResponseDTO de(Contrat contrat) {
        Bien bien = contrat.getBien();
        ContratVente vente = contrat instanceof ContratVente v ? v : null;
        ContratLocation location = contrat instanceof ContratLocation l ? l : null;
        return new ContratResponseDTO(contrat.getId(), contrat.getNumero(), contrat.getType(), contrat.getStatut(),
                new BienResume(bien.getId(), bien.getReference(), bien.getTitre(), bien.getVille(), bien.getStatut()),
                new Personne(bien.getProprietaire().getId(), bien.getProprietaire().getNomComplet(),
                        bien.getProprietaire().getEmail(), bien.getProprietaire().getTelephone()),
                personne(contrat.getClient()), personne(contrat.getAgent()),
                contrat.getDateSignature(), contrat.getCommissionAgence(), contrat.getObservations(),
                vente == null ? null : vente.getPrixConvenu(),
                vente == null ? null : vente.getModePaiement(),
                vente == null ? null : vente.getDateTransfert(),
                location == null ? null : location.getLoyerMensuel(),
                location == null ? null : location.getCaution(),
                location == null ? null : location.getDateDebut(),
                location == null ? null : location.getDateFin(),
                location == null ? null : location.getDureeMois(),
                location == null ? null : location.getJourEcheance(),
                location == null ? null : location.getDateResiliation(),
                location == null ? null : location.getMotifResiliation(),
                contrat.getDateCreation());
    }

    // Vue du client : sans la commission de l'agence, les observations internes ni les coordonnées du propriétaire
    public static ContratResponseDTO pourClient(Contrat contrat) {
        ContratResponseDTO d = de(contrat);
        Personne proprietaire = new Personne(d.proprietaire.id(), d.proprietaire.nomComplet(), null, null);
        return new ContratResponseDTO(d.id, d.numero, d.type, d.statut, d.bien, proprietaire, d.client, d.agent,
                d.dateSignature, null, null, d.prixConvenu, d.modePaiement, d.dateTransfert, d.loyerMensuel,
                d.caution, d.dateDebut, d.dateFin, d.dureeMois, d.jourEcheance, d.dateResiliation,
                d.motifResiliation, d.dateCreation);
    }

    private static Personne personne(Utilisateur u) {
        return new Personne(u.getId(), u.getPrenom() + " " + u.getNom(), u.getEmail(), u.getTelephone());
    }
}
