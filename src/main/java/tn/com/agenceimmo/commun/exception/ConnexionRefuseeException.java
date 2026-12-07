package tn.com.agenceimmo.commun.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Échec de connexion : 401 si les identifiants sont faux, 403 si le compte n'est pas autorisé. */
@Getter
public class ConnexionRefuseeException extends RuntimeException {

    private final HttpStatus status;

    public ConnexionRefuseeException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
