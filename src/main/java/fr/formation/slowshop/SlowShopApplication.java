package fr.formation.slowshop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * SlowShop : une petite boutique en ligne volontairement truffee de goulots
 * d'etranglement, pour servir de cible aux TP Gatling.
 * <p>
 * Chaque endpoint illustre UN type de probleme de performance. Les reglages
 * sont dans application.yml et modifiables a chaud via PATCH /admin/config.
 */
@SpringBootApplication
public class SlowShopApplication {

    public static void main(String[] args) {
        SpringApplication.run(SlowShopApplication.class, args);
    }
}
