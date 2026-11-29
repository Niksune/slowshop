package fr.formation.slowshop.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Corps JSON de POST /api/orders, par exemple :
 * <pre>
 * {"customerId": 42, "items": [{"productId": 12, "quantity": 2}, {"productId": 7, "quantity": 1}]}
 * </pre>
 * Un corps invalide renvoie 400 (pratique pour tester les checks Gatling).
 */
public record OrderRequest(
        @NotNull @Positive Long customerId,
        @NotEmpty @Size(max = 20) List<@Valid Item> items) {

    public record Item(
            @NotNull @Positive Long productId,
            @Min(1) @Max(100) int quantity) {
    }
}
