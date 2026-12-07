package tn.com.agenceimmo.bien.entity;

import java.util.List;

public enum StatutBien {
    DISPONIBLE, RESERVE, VENDU, LOUE, RETIRE;

    /**
     * RG-B5 : changements de statut possibles à la main (cahier des charges, section 4.4).
     * Le passage à VENDU ou LOUE, et le retour de LOUE à DISPONIBLE, dépendent uniquement d'un contrat :
     * ils seront effectués par le module Contrat.
     */
    public List<StatutBien> transitionsManuelles() {
        return switch (this) {
            case DISPONIBLE -> List.of(RESERVE, RETIRE);
            case RESERVE, RETIRE -> List.of(DISPONIBLE);
            case VENDU, LOUE -> List.of();
        };
    }

    /** RG-B4 */
    public boolean estVisitable() {
        return this == DISPONIBLE;
    }

    /** RG-B4 */
    public boolean estContractualisable() {
        return this == DISPONIBLE || this == RESERVE;
    }
}
