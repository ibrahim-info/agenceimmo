package tn.com.agenceimmo.commun.exception;

import lombok.Getter;

import java.util.Map;

/** Champs invalides selon une règle croisée (ex. prix selon le type d'offre) : renvoie HTTP 400. */
@Getter
public class DonneesInvalidesException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public DonneesInvalidesException(Map<String, String> fieldErrors) {
        super("Données invalides");
        this.fieldErrors = fieldErrors;
    }
}
