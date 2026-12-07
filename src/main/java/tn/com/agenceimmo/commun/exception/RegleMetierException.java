package tn.com.agenceimmo.commun.exception;

/** Règle de gestion non respectée : renvoie HTTP 409. */
public class RegleMetierException extends RuntimeException {

    public RegleMetierException(String message) {
        super(message);
    }
}
