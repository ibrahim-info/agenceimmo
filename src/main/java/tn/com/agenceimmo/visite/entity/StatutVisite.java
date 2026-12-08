package tn.com.agenceimmo.visite.entity;

public enum StatutVisite {
    PLANIFIEE, EFFECTUEE, ANNULEE;

    /** RG-V5 et RG-V7 : seule une visite PLANIFIEE peut encore changer (EFFECTUEE et ANNULEE sont définitifs). */
    public boolean estModifiable() {
        return this == PLANIFIEE;
    }
}
