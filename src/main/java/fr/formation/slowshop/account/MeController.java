package fr.formation.slowshop.account;

import fr.formation.slowshop.order.Order;
import fr.formation.slowshop.order.OrderRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

/**
 * Espace client : necessite Authorization: Bearer &lt;token&gt; ou Authorization: Basic ...
 * (voir {@link AuthInterceptor}). Sans en-tete valide : 401.
 */
@RestController
@RequestMapping("/api/me")
public class MeController {

    private final OrderRepository orders;

    public MeController(OrderRepository orders) {
        this.orders = orders;
    }

    /** GET /api/me : qui suis-je ? (et avec quel mecanisme d'authentification) */
    @GetMapping
    public Profile me(@RequestAttribute(AuthInterceptor.CUSTOMER_ID) long customerId,
                      @RequestAttribute(AuthInterceptor.USERNAME) String username,
                      @RequestAttribute(AuthInterceptor.AUTH_METHOD) String authMethod) {
        return new Profile(customerId, username, authMethod);
    }

    /** GET /api/me/orders : les commandes du client connecte, de la plus ancienne a la plus recente. */
    @GetMapping("/orders")
    public List<Order> myOrders(@RequestAttribute(AuthInterceptor.CUSTOMER_ID) long customerId) {
        return orders.all().stream()
                .filter(order -> order.customerId() == customerId)
                .sorted(Comparator.comparingLong(Order::id))
                .toList();
    }

    public record Profile(long customerId, String username, String authMethod) {
    }
}
