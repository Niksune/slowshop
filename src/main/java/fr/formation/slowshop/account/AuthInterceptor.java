package fr.formation.slowshop.account;

import fr.formation.slowshop.bottleneck.Pause;
import fr.formation.slowshop.config.LabSettings;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

/**
 * Protege /api/me/**, /api/auth/logout et /api/cart/checkout.
 * <p>
 * Deux mecanismes acceptes dans l'en-tete Authorization :
 * <ul>
 *   <li>{@code Bearer <token>} : token obtenu par POST /api/auth/login. Verification quasi gratuite.</li>
 *   <li>{@code Basic base64(identifiant:motdepasse)} : le mot de passe est reverifie A CHAQUE requete,
 *       ce qui coute loginLatencyMs a chaque fois (comme un vrai hachage de mot de passe).
 *       Comparer les deux dans un rapport Gatling est parlant.</li>
 * </ul>
 * Sans en-tete valide : 401 + WWW-Authenticate, au format application/problem+json.
 */
public class AuthInterceptor implements HandlerInterceptor {

    /** Attributs de requete lus par les controleurs proteges. */
    public static final String CUSTOMER_ID = "slowshop.customerId";
    public static final String USERNAME = "slowshop.username";
    public static final String AUTH_METHOD = "slowshop.authMethod";

    private final TokenStore tokens;
    private final LabSettings settings;

    public AuthInterceptor(TokenStore tokens, LabSettings settings) {
        this.tokens = tokens;
        this.settings = settings;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || header.isBlank()) {
            return reject(response, "Bearer realm=\"slowshop\"", "En-tete Authorization manquant");
        }

        if (header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            Optional<TokenStore.Account> account = tokens.resolve(header.substring(7).trim());
            if (account.isEmpty()) {
                return reject(response, "Bearer realm=\"slowshop\", error=\"invalid_token\"", "Token inconnu ou expire");
            }
            authenticate(request, account.get().customerId(), account.get().username(), "Bearer");
            return true;
        }

        if (header.regionMatches(true, 0, "Basic ", 0, 6)) {
            Pause.ms(settings.getLoginLatencyMs()); // verification du mot de passe a chaque requete
            String[] credentials = decodeBasic(header.substring(6).trim());
            Optional<Long> customerId = credentials == null
                    ? Optional.empty()
                    : tokens.checkCredentials(credentials[0], credentials[1]);
            if (customerId.isEmpty()) {
                return reject(response, "Basic realm=\"slowshop\"", "Identifiant ou mot de passe incorrect");
            }
            authenticate(request, customerId.get(), credentials[0], "Basic");
            return true;
        }

        return reject(response, "Bearer realm=\"slowshop\"", "Schema d'authentification non supporte (Bearer ou Basic)");
    }

    private static void authenticate(HttpServletRequest request, long customerId, String username, String method) {
        request.setAttribute(CUSTOMER_ID, customerId);
        request.setAttribute(USERNAME, username);
        request.setAttribute(AUTH_METHOD, method);
    }

    private static String[] decodeBasic(String encoded) {
        try {
            String decoded = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
            int colon = decoded.indexOf(':');
            return colon < 0 ? null : new String[]{decoded.substring(0, colon), decoded.substring(colon + 1)};
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private boolean reject(HttpServletResponse response, String challenge, String detail) throws IOException {
        tokens.countRejectedRequest();
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, challenge);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"Non authentifie\",\"status\":401,\"detail\":\""
                + detail + "\"}");
        return false;
    }
}
