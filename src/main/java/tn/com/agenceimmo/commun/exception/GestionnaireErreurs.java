package tn.com.agenceimmo.commun.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.TreeMap;

@RestControllerAdvice
public class GestionnaireErreurs extends ResponseEntityExceptionHandler {

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ResponseEntity<Object> introuvable(RessourceIntrouvableException ex, WebRequest request) {
        return reponse(HttpStatus.NOT_FOUND, ex.getMessage(), null, request);
    }

    @ExceptionHandler(RegleMetierException.class)
    public ResponseEntity<Object> regleMetier(RegleMetierException ex, WebRequest request) {
        return reponse(HttpStatus.CONFLICT, ex.getMessage(), null, request);
    }

    @ExceptionHandler(DonneesInvalidesException.class)
    public ResponseEntity<Object> donneesInvalides(DonneesInvalidesException ex, WebRequest request) {
        return reponse(HttpStatus.BAD_REQUEST, ex.getMessage(), ex.getFieldErrors(), request);
    }

    @ExceptionHandler(ConnexionRefuseeException.class)
    public ResponseEntity<Object> connexionRefusee(ConnexionRefuseeException ex, WebRequest request) {
        return reponse(ex.getStatus(), ex.getMessage(), null, request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Object> nonConnecte(WebRequest request) {
        return reponse(HttpStatus.UNAUTHORIZED, "Vous devez vous connecter.", null, request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> accesRefuse(WebRequest request) {
        return reponse(HttpStatus.FORBIDDEN, "Accès refusé.", null, request);
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<Object> triInvalide(PropertyReferenceException ex, WebRequest request) {
        return reponse(HttpStatus.BAD_REQUEST, "Critère de tri inconnu : " + ex.getPropertyName(), null, request);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<Object> modificationSimultanee(WebRequest request) {
        return reponse(HttpStatus.CONFLICT, "Cet élément vient d'être modifié ailleurs. Rechargez-le puis réessayez.",
                null, request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> integrite(WebRequest request) {
        return reponse(HttpStatus.CONFLICT, "Opération impossible : elle est en conflit avec des données existantes.",
                null, request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> erreurs = new TreeMap<>();
        ex.getFieldErrors().forEach(e -> erreurs.put(e.getField(),
                e.isBindingFailure() ? "Valeur invalide" : e.getDefaultMessage()));
        return reponse(status, "Données invalides", erreurs, request);
    }

    // Autres erreurs Spring MVC (JSON illisible, paramètre du mauvais type, méthode non autorisée...)
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String message = status.is5xxServerError() ? "Erreur interne du serveur"
                : ex instanceof MaxUploadSizeExceededException ? "La photo ne doit pas dépasser 5 Mo."
                : "Requête invalide";
        return reponse(status, message, null, request);
    }

    private ResponseEntity<Object> reponse(HttpStatusCode status, String message, Map<String, String> fieldErrors,
            WebRequest request) {
        String path = ((ServletWebRequest) request).getRequest().getRequestURI();
        return ResponseEntity.status(status).body(new ErreurResponseDTO(LocalDateTime.now(), status.value(),
                HttpStatus.valueOf(status.value()).getReasonPhrase(), message, path, fieldErrors));
    }
}
