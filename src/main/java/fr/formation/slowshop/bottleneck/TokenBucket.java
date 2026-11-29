package fr.formation.slowshop.bottleneck;

import java.util.concurrent.atomic.LongAdder;
import java.util.function.DoubleSupplier;

/**
 * GOULOT : limiteur de debit global (algorithme du seau a jetons).
 * <p>
 * Le seau se remplit de {@code ratePerSecond} jetons par seconde, jusqu'a
 * {@code burst} jetons. Chaque requete consomme un jeton ; s'il n'y en a pas,
 * elle est rejetee immediatement (HTTP 429). Contrairement au pool, on ne fait
 * pas la queue : le temps de reponse reste bon mais le taux d'erreur explose.
 */
public final class TokenBucket {

    private final DoubleSupplier ratePerSecond;
    private final DoubleSupplier burst;
    private double tokens;
    private long lastRefillNanos;
    private final LongAdder accepted = new LongAdder();
    private final LongAdder rejected = new LongAdder();

    public TokenBucket(DoubleSupplier ratePerSecond, DoubleSupplier burst) {
        this.ratePerSecond = ratePerSecond;
        this.burst = burst;
        reset();
    }

    public synchronized boolean tryAcquire() {
        long now = System.nanoTime();
        double capacity = burst.getAsDouble();
        tokens = Math.min(capacity, tokens + (now - lastRefillNanos) / 1_000_000_000.0 * ratePerSecond.getAsDouble());
        lastRefillNanos = now;
        if (tokens >= 1.0) {
            tokens -= 1.0;
            accepted.increment();
            return true;
        }
        rejected.increment();
        return false;
    }

    public synchronized void reset() {
        tokens = burst.getAsDouble();
        lastRefillNanos = System.nanoTime();
        accepted.reset();
        rejected.reset();
    }

    public Stats stats() {
        return new Stats(ratePerSecond.getAsDouble(), burst.getAsDouble(), accepted.sum(), rejected.sum());
    }

    public record Stats(double ratePerSecond, double burst, long accepted, long rejected) {
    }
}
