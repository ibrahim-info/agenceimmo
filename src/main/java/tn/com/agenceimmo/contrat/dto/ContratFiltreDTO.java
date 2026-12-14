package tn.com.agenceimmo.contrat.dto;

import tn.com.agenceimmo.bien.entity.TypeOffre;
import tn.com.agenceimmo.contrat.entity.StatutContrat;

public record ContratFiltreDTO(
        StatutContrat statut,
        Long bienId,
        Long clientId,
        TypeOffre typeOffre
) {
}
