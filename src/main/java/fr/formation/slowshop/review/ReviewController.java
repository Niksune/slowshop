package fr.formation.slowshop.review;

import fr.formation.slowshop.bottleneck.Pause;
import fr.formation.slowshop.catalog.ProductCatalog;
import fr.formation.slowshop.config.LabSettings;
import fr.formation.slowshop.web.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * Avis produit avec photo : envoi multipart/form-data.
 * <pre>
 * curl -i -X POST localhost:8080/api/products/42/reviews \
 *   -F rating=5 -F comment='Tres bien' -F photo=@escargot.jpg;type=image/jpeg
 * </pre>
 * Parties attendues : {@code rating} (1 a 5, obligatoire), {@code comment} (500 caracteres max, optionnel),
 * {@code photo} (image/jpeg ou image/png, 2 Mo max, optionnelle).
 * <p>
 * Traitement simule : reviewProcessingMs + 1 ms par tranche de 10 Ko de photo ("miniature").
 * Les octets recus se voient bien dans le rapport Gatling. La photo n'est pas conservee (seule sa taille).
 */
@RestController
public class ReviewController {

    private static final Set<String> ACCEPTED_TYPES = Set.of(MediaType.IMAGE_JPEG_VALUE, MediaType.IMAGE_PNG_VALUE);

    private final ProductCatalog catalog;
    private final ReviewRepository reviews;
    private final LabSettings settings;

    public ReviewController(ProductCatalog catalog, ReviewRepository reviews, LabSettings settings) {
        this.catalog = catalog;
        this.reviews = reviews;
        this.settings = settings;
    }

    @PostMapping(value = "/api/products/{id}/reviews", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Review> create(@PathVariable long id,
                                         @RequestParam int rating,
                                         @RequestParam(required = false) String comment,
                                         @RequestPart(name = "photo", required = false) MultipartFile photo) {
        if (catalog.findById(id).isEmpty()) {
            throw new NotFoundException("Produit " + id + " introuvable");
        }
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("rating doit etre entre 1 et 5");
        }
        if (comment != null && comment.length() > 500) {
            throw new IllegalArgumentException("comment : 500 caracteres maximum");
        }
        long photoBytes = 0;
        String photoType = null;
        if (photo != null && !photo.isEmpty()) {
            if (photo.getContentType() == null || !ACCEPTED_TYPES.contains(photo.getContentType())) {
                throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "photo : image/jpeg ou image/png attendu, recu " + photo.getContentType());
            }
            photoBytes = photo.getSize();
            photoType = photo.getContentType();
        }
        Pause.ms(settings.getReviewProcessingMs() + photoBytes / 10_240);

        long photoSize = photoBytes;
        String contentType = photoType;
        Review review = reviews.insert(reviewId -> new Review(reviewId, id, rating, comment,
                photoSize, contentType, Instant.now()));
        return ResponseEntity.created(URI.create("/api/products/" + id + "/reviews/" + review.id())).body(review);
    }

    @GetMapping("/api/products/{id}/reviews")
    public List<Review> list(@PathVariable long id) {
        if (catalog.findById(id).isEmpty()) {
            throw new NotFoundException("Produit " + id + " introuvable");
        }
        return reviews.forProduct(id);
    }

    /**
     * Un avis precis : c'est l'URL renvoyee dans l'en-tete Location du POST.
     * Produit inconnu, avis inconnu, ou avis d'un autre produit : 404.
     */
    @GetMapping("/api/products/{id}/reviews/{reviewId}")
    public Review byId(@PathVariable long id, @PathVariable long reviewId) {
        return reviews.findById(reviewId)
                .filter(review -> review.productId() == id)
                .orElseThrow(() -> new NotFoundException("Avis " + reviewId + " introuvable pour le produit " + id));
    }

    public record Review(long id, long productId, int rating, String comment,
                         long photoBytes, String photoContentType, Instant createdAt) {
    }
}
