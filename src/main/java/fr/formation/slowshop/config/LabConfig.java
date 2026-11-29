package fr.formation.slowshop.config;

import fr.formation.slowshop.account.TokenStore;
import fr.formation.slowshop.bottleneck.ConnectionPool;
import fr.formation.slowshop.bottleneck.LeakyStore;
import fr.formation.slowshop.bottleneck.SlowCache;
import fr.formation.slowshop.bottleneck.TokenBucket;
import fr.formation.slowshop.cart.SessionCounter;
import fr.formation.slowshop.catalog.Product;
import fr.formation.slowshop.catalog.ProductCatalog;
import fr.formation.slowshop.order.InvoicePrinter;
import fr.formation.slowshop.order.OrderRepository;
import fr.formation.slowshop.order.OrderService;
import fr.formation.slowshop.review.ReviewRepository;
import fr.formation.slowshop.store.StoreRepository;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cablage des goulots. Chaque composant recoit des "suppliers" sur les reglages
 * (settings::getXxx) plutot que des valeurs : un PATCH /admin/config prend donc
 * effet immediatement, sans redemarrage.
 */
@Configuration
public class LabConfig {

    @Bean
    @ConfigurationProperties(prefix = "slowshop")
    public LabSettings labSettings() {
        return new LabSettings();
    }

    @Bean
    public ProductCatalog productCatalog(LabSettings settings) {
        return new ProductCatalog(settings.getCatalogSize());
    }

    @Bean
    public SlowCache<Long, Product> productCache(LabSettings settings) {
        return new SlowCache<>(settings::getProductCacheSize, settings::getProductCacheTtlSeconds);
    }

    @Bean
    public ConnectionPool orderConnectionPool(LabSettings settings) {
        return new ConnectionPool(settings::getOrderPoolSize);
    }

    @Bean
    public TokenBucket paymentRateLimiter(LabSettings settings) {
        return new TokenBucket(settings::getPaymentRatePerSecond, settings::getPaymentBurst);
    }

    @Bean
    public InvoicePrinter invoicePrinter(LabSettings settings) {
        return new InvoicePrinter(settings::getInvoiceGenerationMs);
    }

    @Bean
    public OrderRepository orderRepository() {
        return new OrderRepository();
    }

    @Bean
    public LeakyStore trackingStore() {
        return new LeakyStore();
    }

    @Bean
    public OrderService orderService(ProductCatalog catalog, OrderRepository repository,
                                     ConnectionPool orderConnectionPool, LabSettings settings) {
        return new OrderService(catalog, repository, orderConnectionPool, settings);
    }

    // --- v3 : authentification, panier en session, avis avec photo ---

    @Bean
    public TokenStore tokenStore(LabSettings settings) {
        return new TokenStore(settings::getTokenTtlSeconds);
    }

    /** Declare comme bean : Spring Boot l'enregistre tout seul comme listener de sessions HTTP. */
    @Bean
    public SessionCounter sessionCounter() {
        return new SessionCounter();
    }

    @Bean
    public ReviewRepository reviewRepository() {
        return new ReviewRepository();
    }

    // --- Magasins : jeu d'endpoints pour les exercices (meme forme que produits + commandes) ---

    @Bean
    public StoreRepository storeRepository() {
        return new StoreRepository();
    }
}
