package fr.formation.slowshop.bottleneck;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.LongAdder;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * GOULOT : pool de connexions BDD de taille fixe (comme HikariCP mal dimensionne).
 * <p>
 * Debit maximal theorique = taille du pool / duree d'utilisation d'une connexion
 * (loi de Little). Au-dela, les requetes font la queue : le temps de reponse
 * grimpe, puis on obtient des 503 quand l'attente depasse le timeout.
 * <p>
 * La capacite est relue a chaque acquisition, ce qui permet de la changer a chaud.
 */
public final class ConnectionPool {

    private final IntSupplier capacity;
    private final ReentrantLock lock = new ReentrantLock(true); // equitable : FIFO
    private final Condition released = lock.newCondition();
    private int inUse;
    private int waiting;
    private final LongAdder acquired = new LongAdder();
    private final LongAdder timeouts = new LongAdder();

    public ConnectionPool(IntSupplier capacity) {
        this.capacity = capacity;
    }

    /**
     * Execute {@code work} en tenant une connexion du pool.
     *
     * @throws PoolExhaustedException si aucune connexion ne s'est liberee a temps
     */
    public <T> T withConnection(long timeoutMs, Supplier<T> work) {
        if (!acquire(timeoutMs)) {
            throw new PoolExhaustedException(
                    "Aucune connexion BDD disponible apres " + timeoutMs + " ms (pool de " + capacity.getAsInt() + ")");
        }
        try {
            return work.get();
        } finally {
            release();
        }
    }

    private boolean acquire(long timeoutMs) {
        long nanos = TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        lock.lock();
        try {
            waiting++;
            try {
                while (inUse >= capacity.getAsInt()) {
                    if (nanos <= 0) {
                        timeouts.increment();
                        return false;
                    }
                    nanos = released.awaitNanos(nanos);
                }
                inUse++;
                acquired.increment();
                return true;
            } finally {
                waiting--;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } finally {
            lock.unlock();
        }
    }

    private void release() {
        lock.lock();
        try {
            inUse--;
            // signalAll : si la capacite a ete augmentee a chaud, plusieurs threads peuvent repartir
            released.signalAll();
        } finally {
            lock.unlock();
        }
    }

    public Stats stats() {
        lock.lock();
        try {
            return new Stats(capacity.getAsInt(), inUse, waiting, acquired.sum(), timeouts.sum());
        } finally {
            lock.unlock();
        }
    }

    public void resetCounters() {
        acquired.reset();
        timeouts.reset();
    }

    public record Stats(int capacity, int inUse, int waiting, long acquired, long timeouts) {
    }
}
