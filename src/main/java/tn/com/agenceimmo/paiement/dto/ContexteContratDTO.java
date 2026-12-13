package tn.com.agenceimmo.paiement.dto;

import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.bien.entity.TypeOffre;
import tn.com.agenceimmo.contrat.dto.ContratResponseDTO.BienResume;
import tn.com.agenceimmo.contrat.dto.ContratResponseDTO.Personne;
import tn.com.agenceimmo.contrat.entity.Contrat;
import tn.com.agenceimmo.contrat.entity.StatutContrat;
import tn.com.agenceimmo.utilisateur.entity.Utilisateur;

// Contrat auquel se rattache un paiement : numéro, bien, client (acheteur ou locataire) et propriétaire.
public record ContexteContratDTO(Long id, String numero, TypeOffre type, StatutContrat statut, BienResume bien,
                                 Personne client, Personne proprietaire) {

    public static ContexteContratDTO de(Contrat contrat) {
        Bien bien = contrat.getBien();
        Utilisateur client = contrat.getClient();
        return new ContexteContratDTO(contrat.getId(), contrat.getNumero(), contrat.getType(), contrat.getStatut(),
                new BienResume(bien.getId(), bien.getReference(), bien.getTitre(), bien.getVille(), bien.getStatut()),
                new Personne(client.getId(), client.getPrenom() + " " + client.getNom(), client.getEmail(),
                        client.getTelephone()),
                new Personne(bien.getProprietaire().getId(), bien.getProprietaire().getNomComplet(), null, null));
    }
}
