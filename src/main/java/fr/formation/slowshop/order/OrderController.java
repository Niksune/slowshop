package fr.formation.slowshop.order;

import fr.formation.slowshop.web.NotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final OrderRepository repository;
    private final InvoicePrinter invoicePrinter;

    public OrderController(OrderService orderService, OrderRepository repository, InvoicePrinter invoicePrinter) {
        this.orderService = orderService;
        this.repository = repository;
        this.invoicePrinter = invoicePrinter;
    }

    /**
     * GOULOT : pool de connexions limite (voir {@link OrderService}).
     * Reglages par defaut : 5 / 0,150 s = ~33 commandes/s max. Au-dela : file d'attente, puis 503.
     * Renvoie 201 + en-tete Location + la commande (dont l'id, a recuperer avec un check Gatling).
     */
    @PostMapping
    public ResponseEntity<Order> create(@Valid @RequestBody OrderRequest request) {
        Order order = orderService.create(request.customerId(), request.items());
        return ResponseEntity.created(URI.create("/api/orders/" + order.id())).body(order);
    }

    /**
     * SAIN : toutes les commandes, triees par id, sans pagination.
     * Attention : la liste grossit avec chaque commande creee (POST /admin/reset pour la vider).
     */
    @GetMapping
    public List<Order> list() {
        return repository.all().stream()
                .sorted(Comparator.comparingLong(Order::id))
                .toList();
    }

    /** SAIN : lecture directe en memoire. */
    @GetMapping("/{id}")
    public Order byId(@PathVariable long id) {
        return find(id);
    }

    /**
     * GOULOT : verrou global (synchronized). Une seule facture a la fois.
     * Par defaut 100 ms par facture = 10 factures/s max, quel que soit le nombre d'utilisateurs.
     */
    @GetMapping(value = "/{id}/invoice", produces = MediaType.TEXT_PLAIN_VALUE)
    public String invoice(@PathVariable long id) {
        return invoicePrinter.print(find(id));
    }

    private Order find(long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Commande " + id + " introuvable"));
    }
}
