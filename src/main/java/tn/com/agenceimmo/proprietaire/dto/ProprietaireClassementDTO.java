package tn.com.agenceimmo.proprietaire.dto;

import tn.com.agenceimmo.proprietaire.entity.Proprietaire;

public record ProprietaireClassementDTO(Long id, String nomComplet, boolean actif, long nombreBiens) {

    public ProprietaireClassementDTO(Proprietaire proprietaire, long nombreBiens) {
        this(proprietaire.getId(), proprietaire.getNomComplet(), proprietaire.isActif(), nombreBiens);
    }
}
