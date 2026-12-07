package tn.com.agenceimmo.commun.exception;

/** Renvoie HTTP 404. */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String message) {
        super(message);
    }
}
