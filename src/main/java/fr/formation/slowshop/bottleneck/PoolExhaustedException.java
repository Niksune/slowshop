package fr.formation.slowshop.bottleneck;

/** Plus aucune connexion disponible dans le pool : traduit en HTTP 503. */
public class PoolExhaustedException extends RuntimeException {
    public PoolExhaustedException(String message) {
        super(message);
    }
}
