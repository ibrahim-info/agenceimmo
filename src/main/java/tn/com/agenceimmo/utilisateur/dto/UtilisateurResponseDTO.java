package tn.com.agenceimmo.utilisateur.dto;

import tn.com.agenceimmo.utilisateur.entity.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record UtilisateurResponseDTO(Long id, String nom, String prenom, String email, String telephone,
                                     RoleUtilisateur role, boolean actif, String matricule, LocalDate dateEmbauche, String cin,
                                     LocalDateTime dateCreation) {

    public static UtilisateurResponseDTO de(Utilisateur u) {
        Agent agent = u instanceof Agent a ? a : null;
        String cin = u instanceof Client client ? client.getCin() : null;
        return new UtilisateurResponseDTO(u.getId(), u.getNom(), u.getPrenom(), u.getEmail(), u.getTelephone(),
                u.getRole(), u.isActif(), agent == null ? null : agent.getMatricule(),
                agent == null ? null : agent.getDateEmbauche(), cin, u.getDateCreation());
    }
}
