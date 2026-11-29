package fr.formation.slowshop.bottleneck;

import java.util.ArrayList;
import java.util.List;

/**
 * GOULOT : fuite memoire. Chaque evenement recu garde un buffer en memoire qui
 * n'est jamais libere (sauf POST /admin/reset).
 * <p>
 * Invisible sur un test court ; sur un test d'endurance, le tas se remplit, le
 * GC tourne de plus en plus souvent et TOUTE l'application ralentit, jusqu'a
 * l'OutOfMemoryError.
 */
public final class LeakyStore {

    private final List<byte[]> retained = new ArrayList<>();
    private long retainedBytes;

    public synchronized void keep(int kilobytes) {
        byte[] buffer = new byte[Math.max(0, kilobytes) * 1024];
        // On ecrit dedans pour que les pages memoire soient reellement utilisees
        for (int i = 0; i < buffer.length; i += 512) {
            buffer[i] = (byte) i;
        }
        retained.add(buffer);
        retainedBytes += buffer.length;
    }

    public synchronized void clear() {
        retained.clear();
        retainedBytes = 0;
    }

    public synchronized Stats stats() {
        return new Stats(retained.size(), Math.round(retainedBytes / 1024.0 / 1024.0 * 10) / 10.0);
    }

    public record Stats(int events, double retainedMb) {
    }
}
