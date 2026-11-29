package fr.formation.slowshop.order;

import fr.formation.slowshop.bottleneck.ConnectionPool;
import fr.formation.slowshop.bottleneck.Pause;
import fr.formation.slowshop.catalog.Product;
import fr.formation.slowshop.catalog.ProductCatalog;
import fr.formation.slowshop.config.LabSettings;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Creation d'une commande, partagee par POST /api/orders et par la validation
 * du panier (POST /api/cart/checkout).
 * <p>
 * GOULOT : pool de connexions limite (orderPoolSize connexions tenues orderHoldMs chacune).
 * Reglages par defaut : 5 / 0,150 s = ~33 commandes/s max. Au-dela : file d'attente, puis 503.
 */
public final class OrderService {

    private final ProductCatalog catalog;
    private final OrderRepository repository;
    private final ConnectionPool pool;
    private final LabSettings settings;

    public OrderService(ProductCatalog catalog, OrderRepository repository, ConnectionPool pool, LabSettings settings) {
        this.catalog = catalog;
        this.repository = repository;
        this.pool = pool;
        this.settings = settings;
    }

    public Order create(long customerId, List<OrderRequest.Item> items) {
        // Validation metier AVANT de prendre une connexion
        List<Order.OrderLine> lines = new ArrayList<>();
        for (OrderRequest.Item item : items) {
            Product product = catalog.findById(item.productId())
                    .orElseThrow(() -> new IllegalArgumentException("Produit inconnu : " + item.productId()));
            BigDecimal lineTotal = product.price().multiply(BigDecimal.valueOf(item.quantity()));
            lines.add(new Order.OrderLine(product.id(), product.name(), product.price(), item.quantity(), lineTotal));
        }
        BigDecimal total = lines.stream().map(Order.OrderLine::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        return pool.withConnection(settings.getOrderPoolTimeoutMs(), () -> {
            Pause.ms(settings.getOrderHoldMs()); // INSERT + COMMIT "lents"
            return repository.insert(id -> new Order(id, customerId, List.copyOf(lines), total,
                    Order.CREATED, Instant.now()));
        });
    }
}
