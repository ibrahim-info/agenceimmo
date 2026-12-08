package tn.com.agenceimmo.visite.dto;

import org.springframework.format.annotation.DateTimeFormat;
import tn.com.agenceimmo.visite.entity.StatutVisite;

import java.time.LocalDateTime;

// Critères de la liste des visites, tous facultatifs et combinables.
public record VisiteFiltreDTO(
        Long agentId,
        Long bienId,
        Long clientId,
        StatutVisite statut,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin
) {

    public VisiteFiltreDTO avecAgent(Long agentId) {
        return new VisiteFiltreDTO(agentId, bienId, clientId, statut, debut, fin);
    }
}
