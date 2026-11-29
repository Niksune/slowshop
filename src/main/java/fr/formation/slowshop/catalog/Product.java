package fr.formation.slowshop.catalog;

import java.math.BigDecimal;

public record Product(
        long id,
        String name,
        String brand,
        String category,
        BigDecimal price,
        int stock,
        String description) {
}
