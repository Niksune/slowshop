package fr.formation.slowshop.payment;

import fr.formation.slowshop.bottleneck.Pause;
import fr.formation.slowshop.bottleneck.RateLimitedException;
import fr.formation.slowshop.bottleneck.TokenBucket;
import fr.formation.slowshop.config.LabSettings;
import fr.formation.slowshop.order.Order;
import fr.formation.slowshop.order.OrderRepository;
import fr.formation.slowshop.web.NotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * GOULOT : limitation de debit (rate limiting) chez le prestataire de paiement.
 * <p>
 * Par defaut 20 paiements/s au total, tous utilisateurs confondus. Au-dela :
 * 429 immediat avec Retry-After. Le temps de reponse reste bon, c'est le taux
 * de KO qui grimpe : on apprend a injecter a debit constant et a lire les erreurs.
 */
@RestController
public class PaymentController {

    private final TokenBucket rateLimiter;
    private final OrderRepository orders;
    private final LabSettings settings;

    public PaymentController(TokenBucket rateLimiter, OrderRepository orders, LabSettings settings) {
        this.rateLimiter = rateLimiter;
        this.orders = orders;
        this.settings = settings;
    }

    /** POST /api/payments  {"orderId": 1, "method": "CARD"} */
    @PostMapping("/api/payments")
    public ResponseEntity<Payment> pay(@Valid @RequestBody PaymentRequest request) {
        if (!rateLimiter.tryAcquire()) {
            throw new RateLimitedException("Limite de " + settings.getPaymentRatePerSecond()
                    + " paiements/s atteinte, reessayez plus tard");
        }
        Order order = orders.findById(request.orderId())
                .orElseThrow(() -> new NotFoundException("Commande " + request.orderId() + " introuvable"));
        if (Order.PAID.equals(order.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Commande " + order.id() + " deja payee");
        }
        Pause.ms(settings.getPaymentLatencyMs()); // appel au prestataire
        orders.update(order.withStatus(Order.PAID));
        Payment payment = new Payment(UUID.randomUUID().toString(), order.id(), order.total(), request.method(), "ACCEPTED");
        return ResponseEntity.status(HttpStatus.CREATED).body(payment);
    }

    public record PaymentRequest(@NotNull @Positive Long orderId, @NotBlank String method) {
    }

    public record Payment(String paymentId, long orderId, BigDecimal amount, String method, String status) {
    }
}
