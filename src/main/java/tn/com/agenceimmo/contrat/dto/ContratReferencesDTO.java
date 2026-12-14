package tn.com.agenceimmo.contrat.dto;

import tn.com.agenceimmo.bien.entity.TypeOffre;

import java.math.BigDecimal;
import java.util.List;

public record ContratReferencesDTO(
        List<BienOption> biens,
        List<PersonneOption> clients,
        List<PersonneOption> agents
) {
    public record BienOption(Long id, String reference, String titre, TypeOffre typeOffre, BigDecimal montantIndicatif) {
    }

    public record PersonneOption(Long id, String nomComplet, String email) {
    }
}
