package fr.formation.slowshop.cart;

import fr.formation.slowshop.account.AuthInterceptor;
import fr.formation.slowshop.catalog.Product;
import fr.formation.slowshop.catalog.ProductCatalog;
import fr.formation.slowshop.order.Order;
import fr.formation.slowshop.order.OrderRequest;
import fr.formation.slowshop.order.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Panier stocke COTE SERVEUR, dans la session HTTP (cookie JSESSIONID).
 * <p>
 * Le panier n'existe que si le client renvoie son cookie : un utilisateur virtuel Gatling
 * le fait tout seul (chaque utilisateur a son propre "cookie jar"). Si on vide les cookies
 * (flushSessionCookies), le panier est perdu : c'est fait pour.
 * <ul>
 *   <li>GET    /api/cart          : contenu du panier (vide si pas de session)</li>
 *   <li>POST   /api/cart/items    : ajoute un produit, {"productId": 42, "quantity": 2}</li>
 *   <li>DELETE /api/cart          : vide le panier</li>
 *   <li>POST   /api/cart/checkout : transforme le panier en commande. Necessite AUSSI
 *       Authorization: Bearer (le client est celui du token). Passe par le pool de commandes.</li>
 * </ul>
 * Cookie optionnel {@code promo=NOEL10} : -10 % affiches sur le panier
 * (pratique pour montrer addCookie dans Gatling).
 */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    static final String CART_ATTRIBUTE = "slowshop.cart";
    private static final String PROMO_CODE = "NOEL10";
    private static final BigDecimal PROMO_RATE = new BigDecimal("0.10");
    private static final int MAX_LINES = 20;

    private final ProductCatalog catalog;
    private final OrderService orderService;

    public CartController(ProductCatalog catalog, OrderService orderService) {
        this.catalog = catalog;
        this.orderService = orderService;
    }

    @GetMapping
    public CartView view(HttpServletRequest request,
                         @CookieValue(name = "promo", required = false) String promo) {
        return toView(existingCart(request), promo);
    }

    @PostMapping("/items")
    public CartView add(@Valid @RequestBody AddItem item, HttpServletRequest request,
                        @CookieValue(name = "promo", required = false) String promo) {
        if (catalog.findById(item.productId()).isEmpty()) {
            throw new IllegalArgumentException("Produit inconnu : " + item.productId());
        }
        HttpSession session = request.getSession(true); // cree la session (et le cookie) si besoin
        Cart cart = (Cart) session.getAttribute(CART_ATTRIBUTE);
        if (cart == null) {
            cart = new Cart();
        }
        synchronized (cart) {
            if (!cart.lines.containsKey(item.productId()) && cart.lines.size() >= MAX_LINES) {
                throw new IllegalArgumentException("Panier plein (" + MAX_LINES + " produits differents maximum)");
            }
            cart.lines.merge(item.productId(), item.quantity(), (a, b) -> Math.min(a + b, 100));
        }
        session.setAttribute(CART_ATTRIBUTE, cart);
        return toView(cart, promo);
    }

    @DeleteMapping
    public ResponseEntity<Void> clear(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(CART_ATTRIBUTE);
        }
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/checkout")
    public ResponseEntity<Order> checkout(HttpServletRequest request,
                                          @RequestAttribute(AuthInterceptor.CUSTOMER_ID) long customerId) {
        Cart cart = existingCart(request);
        List<OrderRequest.Item> items = new ArrayList<>();
        if (cart != null) {
            synchronized (cart) {
                cart.lines.forEach((productId, quantity) -> items.add(new OrderRequest.Item(productId, quantity)));
            }
        }
        if (items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Panier vide : le cookie de session a-t-il bien ete renvoye ?");
        }
        Order order = orderService.create(customerId, items);
        request.getSession().removeAttribute(CART_ATTRIBUTE);
        return ResponseEntity.created(URI.create("/api/orders/" + order.id())).body(order);
    }

    private static Cart existingCart(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (Cart) session.getAttribute(CART_ATTRIBUTE);
    }

    private CartView toView(Cart cart, String promo) {
        List<CartLine> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        int itemCount = 0;
        if (cart != null) {
            Map<Long, Integer> snapshot;
            synchronized (cart) {
                snapshot = new LinkedHashMap<>(cart.lines);
            }
            for (Map.Entry<Long, Integer> line : snapshot.entrySet()) {
                Product product = catalog.findById(line.getKey()).orElseThrow();
                BigDecimal lineTotal = product.price().multiply(BigDecimal.valueOf(line.getValue()));
                lines.add(new CartLine(product.id(), product.name(), product.price(), line.getValue(), lineTotal));
                total = total.add(lineTotal);
                itemCount += line.getValue();
            }
        }
        boolean promoApplied = PROMO_CODE.equals(promo);
        BigDecimal discount = promoApplied
                ? total.multiply(PROMO_RATE).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2);
        return new CartView(lines, itemCount, total.setScale(2, RoundingMode.HALF_UP),
                promoApplied ? PROMO_CODE : null, discount,
                total.subtract(discount).setScale(2, RoundingMode.HALF_UP));
    }

    /** Contenu du panier, garde en session. Serializable par politesse envers Tomcat. */
    static final class Cart implements Serializable {
        private final Map<Long, Integer> lines = new LinkedHashMap<>();
    }

    public record AddItem(@NotNull @Positive Long productId, @Min(1) @Max(100) int quantity) {
    }

    public record CartLine(long productId, String productName, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
    }

    public record CartView(List<CartLine> items, int itemCount, BigDecimal total,
                           String promoCode, BigDecimal discount, BigDecimal totalToPay) {
    }
}
