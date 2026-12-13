package tn.com.agenceimmo.utilisateur.entity;

public enum RoleUtilisateur {
    CLIENT,
    // Un agent assure aussi le suivi des paiements : pas de rôle COMPTABLE séparé
    AGENT,
    ADMIN,
    // Lecture seule sur tout l'espace pro
    DIRECTEUR
}
