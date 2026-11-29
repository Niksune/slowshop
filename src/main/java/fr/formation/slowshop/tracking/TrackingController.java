package fr.formation.slowshop.tracking;

import fr.formation.slowshop.bottleneck.LeakyStore;
import fr.formation.slowshop.config.LabSettings;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * GOULOT : fuite memoire, a mettre en evidence par un test d'endurance.
 * <p>
 * Chaque evenement retient trackingLeakKb Ko pour toujours. 10 Ko x 20 evt/s
 * = ~12 Mo/min : avec un tas de 512 Mo, l'appli entiere commence a ramer au
 * bout de 20-30 min, puis tombe en OutOfMemoryError.
 */
@RestController
public class TrackingController {

    private final LeakyStore store;
    private final LabSettings settings;

    public TrackingController(LeakyStore store, LabSettings settings) {
        this.store = store;
        this.settings = settings;
    }

    /** POST /api/tracking  {"type": "page_view", "page": "/products/42", "customerId": 7} */
    @PostMapping("/api/tracking")
    public ResponseEntity<Ack> track(@Valid @RequestBody TrackingEvent event) {
        store.keep(settings.getTrackingLeakKb());
        return ResponseEntity.accepted().body(new Ack(true, event.type()));
    }

    public record TrackingEvent(@NotBlank String type, String page, Long customerId) {
    }

    public record Ack(boolean accepted, String type) {
    }
}
