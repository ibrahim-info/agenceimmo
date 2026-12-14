package tn.com.agenceimmo.contrat.dto;

import tn.com.agenceimmo.bien.entity.TypeOffre;
import tn.com.agenceimmo.contrat.entity.Contrat;
import tn.com.agenceimmo.contrat.entity.StatutContrat;
import tn.com.agenceimmo.utilisateur.entity.Utilisateur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ContratResponseDTO(
        Long id,
        Long bienId,
        String referenceBien,
        String titreBien,
        TypeOffre typeOffre,
        Long clientId,
        String clientNomComplet,
        Long agentId,
        String agentNomComplet,
        BigDecimal montant,
        LocalDate dateDebut,
        LocalDate dateFin,
        LocalDate dateSignature,
        StatutContrat statut,
        String notes,
        LocalDateTime dateCreation
) {
    public static ContratResponseDTO de(Contrat contrat) {
        return new ContratResponseDTO(
                contrat.getId(),
                contrat.getBien().getId(),
                contrat.getBien().getReference(),
                contrat.getBien().getTitre(),
                contrat.getTypeOffre(),
                contrat.getClient().getId(),
                nomComplet(contrat.getClient()),
                contrat.getAgent().getId(),
                nomComplet(contrat.getAgent()),
                contrat.getMontant(),
                contrat.getDateDebut(),
                contrat.getDateFin(),
                contrat.getDateSignature(),
                contrat.getStatut(),
                contrat.getNotes(),
                contrat.getDateCreation()
        );
    }

    private static String nomComplet(Utilisateur utilisateur) {
        return (utilisateur.getPrenom() == null ? "" : utilisateur.getPrenom() + " ")
                + (utilisateur.getNom() == null ? "" : utilisateur.getNom());
    }
}
