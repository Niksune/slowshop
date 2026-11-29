package fr.formation.slowshop.catalog;

import fr.formation.slowshop.bottleneck.FuzzySearch;
import fr.formation.slowshop.bottleneck.Pause;
import fr.formation.slowshop.bottleneck.SlowCache;
import fr.formation.slowshop.config.LabSettings;
import fr.formation.slowshop.web.NotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductCatalog catalog;
    private final SlowCache<Long, Product> cache;
    private final LabSettings settings;

    public ProductController(ProductCatalog catalog, SlowCache<Long, Product> cache, LabSettings settings) {
        this.catalog = catalog;
        this.cache = cache;
        this.settings = settings;
    }

    /**
     * SAIN : liste paginee, reponse legere et rapide.
     * GET /api/products?page=0&size=20
     */
    @GetMapping
    public Page list(@RequestParam(defaultValue = "0") int page,
                     @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page >= 0 et 1 <= size <= 100");
        }
        List<ProductSummary> content = catalog.page(page, size).stream().map(ProductSummary::of).toList();
        int totalPages = (catalog.size() + size - 1) / size;
        return new Page(page, size, catalog.size(), totalPages, content);
    }

    /**
     * GOULOT : payload enorme. Tout le catalogue (~2 Mo de JSON) sans pagination.
     * Serialisation couteuse + bande passante : regarder les octets recus dans le rapport Gatling.
     */
    @GetMapping("/all")
    public List<Product> all() {
        return catalog.all();
    }

    /**
     * GOULOT : cache LRU devant une "base" lente.
     * Hit = quelques ms ; miss (ou id inexistant -> 404) = productDbLatencyMs.
     */
    @GetMapping("/{id}")
    public Product byId(@PathVariable long id) {
        Product product = cache.get(id, key -> {
            Pause.ms(settings.getProductDbLatencyMs());
            return catalog.findById(key).orElse(null);
        });
        if (product == null) {
            throw new NotFoundException("Produit " + id + " introuvable");
        }
        return product;
    }

    /**
     * GOULOT : CPU. Recherche floue naive sur tout le catalogue.
     * GET /api/products/search?q=clavier
     */
    @GetMapping("/search")
    public List<SearchHit> search(@RequestParam String q,
                                  @RequestParam(defaultValue = "10") int limit) {
        if (q.isBlank() || q.length() > 50) {
            throw new IllegalArgumentException("q doit faire entre 1 et 50 caracteres");
        }
        int boundedLimit = Math.max(1, Math.min(limit, 50));
        List<Product> all = catalog.all();
        return FuzzySearch.search(catalog.names(), q, settings.getSearchCostFactor(), boundedLimit).stream()
                .map(hit -> new SearchHit(ProductSummary.of(all.get(hit.index())), hit.distance()))
                .toList();
    }

    public record Page(int page, int size, int totalElements, int totalPages, List<ProductSummary> content) {
    }

    public record SearchHit(ProductSummary product, int distance) {
    }
}
