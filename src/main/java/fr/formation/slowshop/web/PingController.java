package fr.formation.slowshop.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * REFERENCE : aucun goulot. Sert d'etalon pour mesurer le cout du reseau,
 * de Tomcat et de Spring, et pour le tout premier scenario Gatling.
 */
@RestController
public class PingController {

    @GetMapping("/api/ping")
    public Map<String, Object> ping() {
        return Map.of("status", "ok", "time", Instant.now());
    }
}
