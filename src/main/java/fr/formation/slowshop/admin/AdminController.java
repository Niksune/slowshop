package fr.formation.slowshop.admin;

import fr.formation.slowshop.account.TokenStore;
import fr.formation.slowshop.bottleneck.ConnectionPool;
import fr.formation.slowshop.bottleneck.LeakyStore;
import fr.formation.slowshop.bottleneck.SlowCache;
import fr.formation.slowshop.bottleneck.TokenBucket;
import fr.formation.slowshop.cart.SessionCounter;
import fr.formation.slowshop.catalog.Product;
import fr.formation.slowshop.config.LabSettings;
import fr.formation.slowshop.order.InvoicePrinter;
import fr.formation.slowshop.order.OrderRepository;
import fr.formation.slowshop.review.ReviewRepository;
import fr.formation.slowshop.store.StoreRepository;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.beans.BeansException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.management.ManagementFactory;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pilotage de l'appli pendant la formation (pas de goulot ici).
 * <ul>
 *   <li>GET   /admin/config : reglages courants</li>
 *   <li>PATCH /admin/config : modifier des reglages a chaud, ex. {"orderPoolSize": 20}</li>
 *   <li>GET   /admin/stats  : etat interne des goulots (a afficher a cote du tir)</li>
 *   <li>POST  /admin/reset  : vide commandes, cache, fuite memoire, tokens, avis et compteurs,
 *       et remet les 20 magasins de depart
 *       (les sessions HTTP des paniers expirent d'elles-memes)</li>
 * </ul>
 */
@RestController
@RequestMapping("/admin")
public class AdminController {

    private final LabSettings settings;
    private final OrderRepository orders;
    private final SlowCache<Long, Product> productCache;
    private final ConnectionPool orderPool;
    private final TokenBucket paymentLimiter;
    private final InvoicePrinter invoicePrinter;
    private final LeakyStore trackingStore;
    private final TokenStore tokenStore;
    private final SessionCounter sessionCounter;
    private final ReviewRepository reviews;
    private final StoreRepository stores;

    public AdminController(LabSettings settings, OrderRepository orders, SlowCache<Long, Product> productCache,
                           ConnectionPool orderPool, TokenBucket paymentLimiter, InvoicePrinter invoicePrinter,
                           LeakyStore trackingStore, TokenStore tokenStore, SessionCounter sessionCounter,
                           ReviewRepository reviews, StoreRepository stores) {
        this.settings = settings;
        this.orders = orders;
        this.productCache = productCache;
        this.orderPool = orderPool;
        this.paymentLimiter = paymentLimiter;
        this.invoicePrinter = invoicePrinter;
        this.trackingStore = trackingStore;
        this.tokenStore = tokenStore;
        this.sessionCounter = sessionCounter;
        this.reviews = reviews;
        this.stores = stores;
    }

    @GetMapping("/config")
    public LabSettings config() {
        return settings;
    }

    @PatchMapping("/config")
    public LabSettings updateConfig(@RequestBody Map<String, Object> changes) {
        BeanWrapper wrapper = new BeanWrapperImpl(settings);
        for (Map.Entry<String, Object> change : changes.entrySet()) {
            String property = change.getKey();
            if ("catalogSize".equals(property)) {
                throw new IllegalArgumentException("catalogSize n'est lu qu'au demarrage (application.yml)");
            }
            if (!wrapper.isWritableProperty(property)) {
                throw new IllegalArgumentException("Reglage inconnu : " + property + " (voir GET /admin/config)");
            }
            try {
                wrapper.setPropertyValue(property, change.getValue());
            } catch (BeansException e) {
                throw new IllegalArgumentException("Valeur invalide pour " + property + " : " + change.getValue());
            }
        }
        return settings;
    }

    @PostMapping("/reset")
    public Map<String, Object> reset() {
        orders.clear();
        productCache.clear();
        trackingStore.clear();
        orderPool.resetCounters();
        paymentLimiter.reset();
        tokenStore.clear();
        sessionCounter.resetCreated();
        reviews.clear();
        stores.reset();
        System.gc(); // pour que la memoire liberee se voie tout de suite dans /admin/stats
        return stats();
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        Runtime rt = Runtime.getRuntime();
        Map<String, Object> jvm = new LinkedHashMap<>();
        jvm.put("uptime", Duration.ofMillis(ManagementFactory.getRuntimeMXBean().getUptime()).withNanos(0).toString());
        jvm.put("heapUsedMb", (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024));
        jvm.put("heapMaxMb", rt.maxMemory() / (1024 * 1024));
        jvm.put("cpus", rt.availableProcessors());
        jvm.put("liveThreads", ManagementFactory.getThreadMXBean().getThreadCount());

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("jvm", jvm);
        stats.put("orders", Map.of("count", orders.count()));
        stats.put("productCache", productCache.stats());
        stats.put("orderPool", orderPool.stats());
        stats.put("invoice", Map.of("threadsWaitingForLock", invoicePrinter.waitingThreads()));
        stats.put("paymentLimiter", paymentLimiter.stats());
        stats.put("trackingLeak", trackingStore.stats());
        stats.put("auth", tokenStore.stats());
        stats.put("cartSessions", sessionCounter.stats());
        stats.put("reviews", reviews.stats());
        stats.put("stores", Map.of("count", stores.count()));
        stats.put("hint", "Threads Tomcat occupes : /actuator/metrics/tomcat.threads.busy");
        return stats;
    }
}
