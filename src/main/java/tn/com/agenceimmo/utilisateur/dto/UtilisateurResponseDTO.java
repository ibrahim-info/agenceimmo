package tn.com.agenceimmo.utilisateur.dto;

import tn.com.agenceimmo.utilisateur.entity.*;

import java.time.LocalDateTime;

public record UtilisateurResponseDTO(Long id, String nom, String prenom, String email, String telephone,
                                     RoleUtilisateur role, boolean actif, String matricule,
                                     LocalDateTime dateCreation) {

    public static UtilisateurResponseDTO de(Utilisateur u) {
        String matricule = u instanceof Agent agent ? agent.getMatricule() : null;
        return new UtilisateurResponseDTO(u.getId(), u.getNom(), u.getPrenom(), u.getEmail(), u.getTelephone(),
                u.getRole(), u.isActif(), matricule, u.getDateCreation());
    }
}
