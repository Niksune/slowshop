package fr.formation.slowshop.order;

import fr.formation.slowshop.bottleneck.Pause;
import fr.formation.slowshop.catalog.ProductCatalog;
import fr.formation.slowshop.catalog.ProductSummary;
import fr.formation.slowshop.config.LabSettings;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * GOULOT : degradation progressive (scan complet sans index).
 * <p>
 * Pour recommander des produits, on parcourt TOUTES les commandes existantes.
 * Le temps de reponse est proportionnel au nombre de commandes : au debut d'un
 * tir c'est rapide, puis ca se degrade au fur et a mesure que le scenario
 * "commande" remplit la table. Typique d'un index manquant en base.
 */
@RestController
public class RecommendationController {

    private static final int MAX_RESULTS = 5;

    private final OrderRepository repository;
    private final ProductCatalog catalog;
    private final LabSettings settings;

    public RecommendationController(OrderRepository repository, ProductCatalog catalog, LabSettings settings) {
        this.repository = repository;
        this.catalog = catalog;
        this.settings = settings;
    }

    @GetMapping("/api/customers/{customerId}/recommendations")
    public Recommendations recommend(@PathVariable long customerId) {
        Collection<Order> allOrders = List.copyOf(repository.all());

        // "Full table scan" : cout fixe + cout par ligne parcourue
        Pause.micros(settings.getRecoBaseMs() * 1000 + allOrders.size() * settings.getRecoMicrosPerOrder());

        Set<Long> alreadyBought = new HashSet<>();
        for (Order o : allOrders) {
            if (o.customerId() == customerId) {
                o.lines().forEach(l -> alreadyBought.add(l.productId()));
            }
        }

        // Produits achetes par les clients qui ont achete la meme chose ("ils ont aussi achete")
        Map<Long, Integer> scores = new HashMap<>();
        Map<Long, Integer> popularity = new HashMap<>();
        for (Order o : allOrders) {
            boolean related = o.customerId() != customerId
                    && o.lines().stream().anyMatch(l -> alreadyBought.contains(l.productId()));
            for (Order.OrderLine l : o.lines()) {
                popularity.merge(l.productId(), l.quantity(), Integer::sum);
                if (related && !alreadyBought.contains(l.productId())) {
                    scores.merge(l.productId(), l.quantity(), Integer::sum);
                }
            }
        }
        Map<Long, Integer> ranking = scores.isEmpty() ? popularity : scores;
        String strategy = scores.isEmpty() ? (popularity.isEmpty() ? "default" : "best-sellers") : "also-bought";

        List<ProductSummary> products = ranking.entrySet().stream()
                .filter(e -> !alreadyBought.contains(e.getKey()))
                .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(MAX_RESULTS)
                .map(e -> catalog.findById(e.getKey()))
                .flatMap(Optional::stream)
                .map(ProductSummary::of)
                .toList();
        if (products.isEmpty()) {
            products = catalog.page(0, MAX_RESULTS).stream().map(ProductSummary::of).toList();
        }
        return new Recommendations(customerId, allOrders.size(), strategy, products);
    }

    public record Recommendations(long customerId, int scannedOrders, String strategy, List<ProductSummary> products) {
    }
}
