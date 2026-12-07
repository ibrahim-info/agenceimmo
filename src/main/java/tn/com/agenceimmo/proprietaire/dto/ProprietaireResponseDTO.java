package tn.com.agenceimmo.proprietaire.dto;

import tn.com.agenceimmo.proprietaire.entity.Proprietaire;
import tn.com.agenceimmo.proprietaire.entity.TypePersonne;

import java.time.LocalDate;

public record ProprietaireResponseDTO(
        Long id,
        TypePersonne typePersonne,
        String nomComplet,
        String nom,
        String prenom,
        String raisonSociale,
        String cin,
        String matriculeFiscal,
        String email,
        String telephone,
        String adresse,
        boolean actif,
        LocalDate dateInscription
) {

    public static ProprietaireResponseDTO de(Proprietaire p) {
        return new ProprietaireResponseDTO(p.getId(), p.getTypePersonne(), p.getNomComplet(), p.getNom(),
                p.getPrenom(), p.getRaisonSociale(), p.getCin(), p.getMatriculeFiscal(), p.getEmail(),
                p.getTelephone(), p.getAdresse(), p.isActif(), p.getDateInscription());
    }
}
