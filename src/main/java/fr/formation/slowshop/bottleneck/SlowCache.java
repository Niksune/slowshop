package fr.formation.slowshop.bottleneck;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.concurrent.atomic.LongAdder;

/**
 * GOULOT : petit cache LRU avec TTL devant une source lente.
 * <p>
 * Cache hit : reponse quasi instantanee. Cache miss : on paie la latence de la
 * source. Le temps de reponse depend donc enormement du jeu de donnees injecte
 * (peu d'ids distincts = tout est en cache ; ids aleatoires sur tout le
 * catalogue = presque que des miss) et de la phase de chauffe.
 * <p>
 * Les entrees "introuvables" (loader qui renvoie null) ne sont pas mises en
 * cache : un 404 coute aussi cher qu'un miss.
 */
public final class SlowCache<K, V> {

    private record Entry<V>(V value, long expiresAtNanos) {
    }

    private final LinkedHashMap<K, Entry<V>> map = new LinkedHashMap<>(256, 0.75f, true);
    private final IntSupplier maxSize;
    private final LongSupplier ttlSeconds;
    private final LongAdder hits = new LongAdder();
    private final LongAdder misses = new LongAdder();

    public SlowCache(IntSupplier maxSize, LongSupplier ttlSeconds) {
        this.maxSize = maxSize;
        this.ttlSeconds = ttlSeconds;
    }

    public V get(K key, Function<K, V> slowLoader) {
        long now = System.nanoTime();
        synchronized (map) {
            Entry<V> e = map.get(key);
            if (e != null) {
                if (e.expiresAtNanos() > now) {
                    hits.increment();
                    return e.value();
                }
                map.remove(key);
            }
        }
        misses.increment();
        // Chargement HORS verrou : plusieurs miss simultanes chargent en parallele
        V value = slowLoader.apply(key);
        if (value != null) {
            long expiresAt = System.nanoTime() + ttlSeconds.getAsLong() * 1_000_000_000L;
            synchronized (map) {
                map.put(key, new Entry<>(value, expiresAt));
                evictIfNeeded();
            }
        }
        return value;
    }

    private void evictIfNeeded() {
        int max = Math.max(0, maxSize.getAsInt());
        Iterator<K> it = map.keySet().iterator(); // ordre d'acces : le moins recent en premier
        while (map.size() > max && it.hasNext()) {
            it.next();
            it.remove();
        }
    }

    public void clear() {
        synchronized (map) {
            map.clear();
        }
        hits.reset();
        misses.reset();
    }

    public Stats stats() {
        int size;
        synchronized (map) {
            size = map.size();
        }
        long h = hits.sum();
        long m = misses.sum();
        double ratio = (h + m) == 0 ? 0.0 : (double) h / (h + m);
        return new Stats(size, maxSize.getAsInt(), h, m, Math.round(ratio * 1000) / 1000.0);
    }

    public record Stats(int size, int maxSize, long hits, long misses, double hitRatio) {
    }
}
