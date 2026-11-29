package fr.formation.slowshop.cart;

import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Compte les sessions HTTP ouvertes (une par panier). Affiche dans GET /admin/stats.
 * <p>
 * A observer pendant un tir : chaque utilisateur virtuel qui ajoute au panier cree une session
 * qui reste en memoire jusqu'a son expiration (server.servlet.session.timeout, 10 min ici),
 * meme apres la fin du scenario.
 */
public class SessionCounter implements HttpSessionListener {

    private final AtomicLong active = new AtomicLong();
    private final AtomicLong created = new AtomicLong();

    @Override
    public void sessionCreated(HttpSessionEvent event) {
        active.incrementAndGet();
        created.incrementAndGet();
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent event) {
        active.decrementAndGet();
    }

    public void resetCreated() {
        created.set(0);
    }

    public Map<String, Object> stats() {
        return Map.of("activeSessions", active.get(), "createdSinceReset", created.get());
    }
}
