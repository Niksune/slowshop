package fr.formation.slowshop.order;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongFunction;

/** "Table" des commandes, en memoire. Elle grossit pendant les tirs (videe par POST /admin/reset). */
public final class OrderRepository {

    private final Map<Long, Order> orders = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public Order insert(LongFunction<Order> factory) {
        long id = sequence.incrementAndGet();
        Order order = factory.apply(id);
        orders.put(id, order);
        return order;
    }

    public void update(Order order) {
        orders.put(order.id(), order);
    }

    public Optional<Order> findById(long id) {
        return Optional.ofNullable(orders.get(id));
    }

    public Collection<Order> all() {
        return orders.values();
    }

    public int count() {
        return orders.size();
    }

    public void clear() {
        orders.clear();
        sequence.set(0);
    }
}
