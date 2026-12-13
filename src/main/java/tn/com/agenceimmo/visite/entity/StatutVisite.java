package tn.com.agenceimmo.visite.entity;

import java.util.Set;

/**
 * Cycle de vie d'une visite.
 * DEMANDEE : demande envoyée par un client depuis son espace, pas encore traitée (sans agent).
 * PLANIFIEE : créneau confirmé par l'agence, avec un agent (RG-V2, RG-V3 vérifiées).
 * EFFECTUEE, ANNULEE, REFUSEE : statuts définitifs (RG-V5).
 */
public enum StatutVisite {
    DEMANDEE, PLANIFIEE, EFFECTUEE, ANNULEE, REFUSEE;

    /** Visites qui occupent un créneau : elles comptent pour la détection des chevauchements. */
    public static final Set<StatutVisite> OCCUPANT_UN_CRENEAU = Set.of(PLANIFIEE, EFFECTUEE);

    /** Visites encore ouvertes : un client n'en a qu'une à la fois par bien. */
    public static final Set<StatutVisite> EN_COURS = Set.of(DEMANDEE, PLANIFIEE);
}
