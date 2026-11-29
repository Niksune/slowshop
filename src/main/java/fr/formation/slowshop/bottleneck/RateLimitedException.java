package fr.formation.slowshop.bottleneck;

/** Debit maximal depasse : traduit en HTTP 429 Too Many Requests. */
public class RateLimitedException extends RuntimeException {
    public RateLimitedException(String message) {
        super(message);
    }
}
