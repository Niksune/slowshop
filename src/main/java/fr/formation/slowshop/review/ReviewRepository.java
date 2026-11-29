package fr.formation.slowshop.review;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongFunction;

/** "Table" des avis, en memoire (videe par POST /admin/reset). */
public final class ReviewRepository {

    private final Map<Long, ReviewController.Review> reviews = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();
    private final AtomicLong photoBytes = new AtomicLong();

    public ReviewController.Review insert(LongFunction<ReviewController.Review> factory) {
        long id = sequence.incrementAndGet();
        ReviewController.Review review = factory.apply(id);
        reviews.put(id, review);
        photoBytes.addAndGet(review.photoBytes());
        return review;
    }

    public Optional<ReviewController.Review> findById(long reviewId) {
        return Optional.ofNullable(reviews.get(reviewId));
    }

    public List<ReviewController.Review> forProduct(long productId) {
        return reviews.values().stream()
                .filter(review -> review.productId() == productId)
                .sorted(Comparator.comparingLong(ReviewController.Review::id))
                .toList();
    }

    public void clear() {
        reviews.clear();
        sequence.set(0);
        photoBytes.set(0);
    }

    public Map<String, Object> stats() {
        return Map.of("count", reviews.size(), "photoMbReceived", photoBytes.get() / (1024 * 1024));
    }
}
