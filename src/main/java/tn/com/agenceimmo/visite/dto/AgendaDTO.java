package tn.com.agenceimmo.visite.dto;

import java.util.List;

// Page d'accueil de l'agent : visites planifiées du jour et de la semaine en cours
public record AgendaDTO(List<VisiteResponseDTO> aujourdhui, List<VisiteResponseDTO> semaine) {
}
