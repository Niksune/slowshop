package fr.formation.slowshop.bottleneck;

/** Le service tiers simule a echoue : traduit en HTTP 502 Bad Gateway. */
public class UpstreamException extends RuntimeException {
    public UpstreamException(String message) {
        super(message);
    }
}
