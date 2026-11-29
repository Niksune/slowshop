package fr.formation.slowshop.shipping;

import fr.formation.slowshop.bottleneck.Pause;
import fr.formation.slowshop.bottleneck.UpstreamException;
import fr.formation.slowshop.config.LabSettings;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.concurrent.ThreadLocalRandom;

/**
 * GOULOT : dependance externe a latence "longue traine" + erreurs aleatoires.
 * <p>
 * Par defaut : 90 % des appels en 50-120 ms, 9 % a 600 ms, 1 % a 3 s, et 2 %
 * d'erreurs 502. La moyenne semble correcte, mais le p95/p99 et le max racontent
 * une autre histoire : parfait pour apprendre a lire les percentiles.
 * La charge n'a AUCUN effet ici (le tiers est suppose infiniment scalable).
 */
@RestController
public class ShippingController {

    private final LabSettings settings;

    public ShippingController(LabSettings settings) {
        this.settings = settings;
    }

    /** GET /api/shipping/quote?zip=44800&weightKg=2.5 */
    @GetMapping("/api/shipping/quote")
    public Quote quote(@RequestParam String zip,
                       @RequestParam(defaultValue = "1.0") double weightKg) {
        if (!zip.matches("\\d{5}")) {
            throw new IllegalArgumentException("zip doit contenir 5 chiffres");
        }
        if (weightKg <= 0 || weightKg > 50) {
            throw new IllegalArgumentException("weightKg doit etre entre 0 et 50");
        }

        ThreadLocalRandom random = ThreadLocalRandom.current();
        Pause.ms(sampleLatency(random));
        if (random.nextDouble() < settings.getShippingErrorRate()) {
            throw new UpstreamException("Le transporteur LoireExpress ne repond pas");
        }

        boolean overseas = zip.startsWith("97") || zip.startsWith("98");
        BigDecimal price = BigDecimal.valueOf(4.90 + weightKg * 1.20 + (overseas ? 15 : 0))
                .setScale(2, RoundingMode.HALF_UP);
        return new Quote(zip, weightKg, "LoireExpress", price, overseas ? 7 : 2);
    }

    private long sampleLatency(ThreadLocalRandom random) {
        double roll = random.nextDouble();
        if (roll < settings.getShippingVerySlowRate()) {
            return settings.getShippingVerySlowMs();
        }
        if (roll < settings.getShippingVerySlowRate() + settings.getShippingSlowRate()) {
            return settings.getShippingSlowMs();
        }
        long min = Math.min(settings.getShippingMinMs(), settings.getShippingMaxMs());
        long max = Math.max(settings.getShippingMinMs(), settings.getShippingMaxMs());
        return random.nextLong(min, max + 1);
    }

    public record Quote(String zip, double weightKg, String carrier, BigDecimal price, int estimatedDays) {
    }
}
