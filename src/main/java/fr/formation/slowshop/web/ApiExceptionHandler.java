package fr.formation.slowshop.web;

import fr.formation.slowshop.bottleneck.PoolExhaustedException;
import fr.formation.slowshop.bottleneck.RateLimitedException;
import fr.formation.slowshop.bottleneck.UpstreamException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * Traduit les exceptions "metier" des goulots en codes HTTP explicites,
 * au format application/problem+json (RFC 9457).
 * Les erreurs de validation (400) sont gerees par Spring Boot
 * (spring.mvc.problemdetails.enabled=true).
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ProblemDetail> notFound(NotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Ressource introuvable", e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> badRequest(IllegalArgumentException e) {
        return problem(HttpStatus.BAD_REQUEST, "Requete invalide", e.getMessage());
    }

    @ExceptionHandler(PoolExhaustedException.class)
    public ResponseEntity<ProblemDetail> poolExhausted(PoolExhaustedException e) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Pool de connexions epuise", e.getMessage());
    }

    @ExceptionHandler(RateLimitedException.class)
    public ResponseEntity<ProblemDetail> rateLimited(RateLimitedException e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, e.getMessage());
        pd.setTitle("Trop de requetes");
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, "1")
                .body(pd);
    }

    @ExceptionHandler(UpstreamException.class)
    public ResponseEntity<ProblemDetail> upstream(UpstreamException e) {
        return problem(HttpStatus.BAD_GATEWAY, "Service tiers en erreur", e.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ProblemDetail> tooLarge(MaxUploadSizeExceededException e) {
        return problem(HttpStatus.PAYLOAD_TOO_LARGE, "Fichier trop gros", "Taille maximum : 2 Mo par fichier");
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String title, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(title);
        return ResponseEntity.status(status).body(pd);
    }
}
