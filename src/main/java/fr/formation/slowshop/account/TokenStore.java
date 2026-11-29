package fr.formation.slowshop.account;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Comptes clients et jetons d'acces (tokens), en memoire.
 * <p>
 * Comptes : n'importe quel identifiant de la forme {@code clientN} (N de 1 a 100 000),
 * mot de passe {@code slowshop}. Le customerId est N : client42 = client 42.
 * <p>
 * Un token est valable {@code tokenTtlSeconds} (900 s par defaut, modifiable a chaud :
 * le passer a 10 s permet de montrer l'expiration en plein tir).
 */
public final class TokenStore {

    public static final String PASSWORD = "slowshop";
    private static final Pattern USERNAME = Pattern.compile("client(\\d{1,6})");
    private static final int MAX_CUSTOMER_ID = 100_000;

    private final Map<String, Account> tokens = new ConcurrentHashMap<>();
    private final LongSupplier ttlSeconds;
    private final AtomicLong logins = new AtomicLong();
    private final AtomicLong loginFailures = new AtomicLong();
    private final AtomicLong rejectedRequests = new AtomicLong();

    public TokenStore(LongSupplier ttlSeconds) {
        this.ttlSeconds = ttlSeconds;
    }

    /** Verifie un couple identifiant / mot de passe. Renvoie le customerId si c'est bon. */
    public Optional<Long> checkCredentials(String username, String password) {
        if (username == null || !PASSWORD.equals(password)) {
            return Optional.empty();
        }
        Matcher matcher = USERNAME.matcher(username);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        long id = Long.parseLong(matcher.group(1));
        return (id >= 1 && id <= MAX_CUSTOMER_ID) ? Optional.of(id) : Optional.empty();
    }

    /** Cree un nouveau token pour ce client. */
    public String issue(long customerId, String username) {
        if (logins.incrementAndGet() % 1000 == 0) {
            purgeExpired();
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        tokens.put(token, new Account(customerId, username, Instant.now().plusSeconds(ttlSeconds.getAsLong())));
        return token;
    }

    /** Retrouve le compte associe a un token, s'il existe et n'a pas expire. */
    public Optional<Account> resolve(String token) {
        Account account = tokens.get(token);
        if (account == null) {
            return Optional.empty();
        }
        if (account.expiresAt().isBefore(Instant.now())) {
            tokens.remove(token);
            return Optional.empty();
        }
        return Optional.of(account);
    }

    public void revoke(String token) {
        tokens.remove(token);
    }

    public void countLoginFailure() {
        loginFailures.incrementAndGet();
    }

    public void countRejectedRequest() {
        rejectedRequests.incrementAndGet();
    }

    public long ttlSeconds() {
        return ttlSeconds.getAsLong();
    }

    public void clear() {
        tokens.clear();
        logins.set(0);
        loginFailures.set(0);
        rejectedRequests.set(0);
    }

    public Map<String, Object> stats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("activeTokens", tokens.size());
        stats.put("logins", logins.get());
        stats.put("loginFailures", loginFailures.get());
        stats.put("rejected401", rejectedRequests.get());
        return stats;
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        tokens.values().removeIf(account -> account.expiresAt().isBefore(now));
    }

    public record Account(long customerId, String username, Instant expiresAt) {
    }
}
