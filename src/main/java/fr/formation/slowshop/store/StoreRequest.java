package fr.formation.slowshop.store;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps JSON de POST /api/stores, par exemple :
 * <pre>
 * {"name": "SlowShop Atlantis", "city": "Saint-Herblain"}
 * </pre>
 * Nom ou ville vide (ou plus de 60 caracteres) : 400.
 */
public record StoreRequest(
        @NotBlank @Size(max = 60) String name,
        @NotBlank @Size(max = 60) String city) {
}
