package fr.formation.slowshop.account;

import fr.formation.slowshop.bottleneck.Pause;
import fr.formation.slowshop.config.LabSettings;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Authentification par formulaire, qui renvoie un token.
 * <pre>
 * curl -X POST localhost:8080/api/auth/login -d 'username=client42&amp;password=slowshop'
 * -&gt; {"token":"3f9c...","tokenType":"Bearer","expiresInSeconds":900,"customerId":42}
 * </pre>
 * GOULOT LEGER : chaque login coute loginLatencyMs (50 ms, "hachage du mot de passe").
 * Se reconnecter avant chaque requete au lieu de reutiliser le token se voit tout de suite
 * dans le rapport Gatling.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final TokenStore tokens;
    private final LabSettings settings;

    public AuthController(TokenStore tokens, LabSettings settings) {
        this.tokens = tokens;
        this.settings = settings;
    }

    /** POST /api/auth/login, corps application/x-www-form-urlencoded : username=client42&amp;password=slowshop */
    @PostMapping(value = "/login", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<?> login(@RequestParam String username, @RequestParam String password) {
        Pause.ms(settings.getLoginLatencyMs());
        Optional<Long> customerId = tokens.checkCredentials(username, password);
        if (customerId.isEmpty()) {
            tokens.countLoginFailure();
            ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,
                    "Identifiant ou mot de passe incorrect (comptes : client1 a client100000, mot de passe : slowshop)");
            pd.setTitle("Echec d'authentification");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(pd);
        }
        String token = tokens.issue(customerId.get(), username);
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(new LoginResponse(token, "Bearer", tokens.ttlSeconds(), customerId.get()));
    }

    /** POST /api/auth/logout avec Authorization: Bearer ... : le token n'est plus utilisable. */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            tokens.revoke(header.substring(7).trim());
        }
        return ResponseEntity.noContent().build();
    }

    public record LoginResponse(String token, String tokenType, long expiresInSeconds, long customerId) {
    }
}
