package fr.formation.slowshop.bottleneck;

/**
 * Simule un temps d'attente "I/O" (base de donnees, service distant...).
 * Le thread de requete est bloque mais ne consomme pas de CPU.
 */
public final class Pause {

    private Pause() {
    }

    public static void ms(long millis) {
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrompu pendant une pause simulee", e);
        }
    }

    public static void micros(long micros) {
        if (micros <= 0) {
            return;
        }
        try {
            Thread.sleep(micros / 1000, (int) (micros % 1000) * 1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrompu pendant une pause simulee", e);
        }
    }
}
