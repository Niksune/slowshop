package fr.formation.slowshop.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record Order(
        long id,
        long customerId,
        List<OrderLine> lines,
        BigDecimal total,
        String status,
        Instant createdAt) {

    public static final String CREATED = "CREATED";
    public static final String PAID = "PAID";

    public Order withStatus(String newStatus) {
        return new Order(id, customerId, lines, total, newStatus, createdAt);
    }

    public record OrderLine(long productId, String productName, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
    }
}
