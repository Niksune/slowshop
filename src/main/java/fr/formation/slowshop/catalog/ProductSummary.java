package fr.formation.slowshop.catalog;

import java.math.BigDecimal;

/** Vue allegee d'un produit (listes, recherche, recommandations). */
public record ProductSummary(long id, String name, String category, BigDecimal price) {

    public static ProductSummary of(Product p) {
        return new ProductSummary(p.id(), p.name(), p.category(), p.price());
    }
}
