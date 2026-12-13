package tn.com.agenceimmo.contrat.dto;

import tn.com.agenceimmo.bien.entity.TypeOffre;
import tn.com.agenceimmo.contrat.entity.StatutContrat;

import java.time.LocalDate;

// Critères de recherche, tous facultatifs et combinables. du / au : période de signature.
public record ContratFiltreDTO(
        String numero,
        TypeOffre type,
        StatutContrat statut,
        Long bienId,
        Long clientId,
        Long agentId,
        LocalDate du,
        LocalDate au,
        Boolean finProche
) {
}
