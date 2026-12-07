package tn.com.agenceimmo.bien.dto;

import tn.com.agenceimmo.bien.entity.StatutBien;

import java.util.List;

public record RepartitionDTO(List<ParStatut> parStatut, List<ParVille> parVille) {

    public record ParStatut(StatutBien statut, long total) {
    }

    public record ParVille(String ville, long total) {
    }
}
