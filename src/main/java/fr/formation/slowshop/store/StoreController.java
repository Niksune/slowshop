package fr.formation.slowshop.store;

import fr.formation.slowshop.web.NotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * Magasins : le "jeu d'exercices", meme forme que produits + commandes
 * (une liste, une lecture par id, une creation qui renvoie un id, une relecture par cet id).
 * Aucun goulot volontaire : tout est en memoire et rapide.
 */
@RestController
@RequestMapping("/api/stores")
public class StoreController {

    private final StoreRepository repository;

    public StoreController(StoreRepository repository) {
        this.repository = repository;
    }

    /**
     * SAIN : tous les magasins, tries par id, sans pagination.
     * Attention : la liste grossit avec chaque POST (POST /admin/reset pour revenir aux 20 de depart).
     */
    @GetMapping
    public List<Store> list() {
        return repository.all();
    }

    /** SAIN : lecture directe en memoire. Id inconnu : 404. */
    @GetMapping("/{id}")
    public Store byId(@PathVariable long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Magasin " + id + " introuvable"));
    }

    /**
     * SAIN : creation. Renvoie 201 + en-tete Location + le magasin (dont l'id, a recuperer avec un check Gatling).
     * Corps invalide : 400.
     */
    @PostMapping
    public ResponseEntity<Store> create(@Valid @RequestBody StoreRequest request) {
        Store store = repository.insert(request.name().trim(), request.city().trim());
        return ResponseEntity.created(URI.create("/api/stores/" + store.id())).body(store);
    }
}
