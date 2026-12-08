package tn.com.agenceimmo.visite.dto;

// Statistiques : nombre de visites (hors annulées) d'un bien pour un mois donné
public record VisitesParBienEtMoisDTO(Long bienId, String reference, Integer annee, Integer mois, Long nombreVisites) {
}
