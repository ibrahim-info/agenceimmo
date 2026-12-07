package tn.com.agenceimmo.security;

import tn.com.agenceimmo.utilisateur.entity.RoleUtilisateur;

/** Utilisateur authentifié, accessible dans les contrôleurs avec @AuthenticationPrincipal. */
public record UtilisateurConnecte(Long id, RoleUtilisateur role) {
}
