package fr.formation.slowshop.store;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * "Table" des magasins, en memoire, triee par id.
 * Rien n'est persiste : la table repart des 20 magasins de depart a chaque redemarrage de l'appli.
 * Demarre avec 20 magasins (ids 1 a 20, un par ville de {@link #SEED_CITIES}), puis grossit avec les POST.
 * POST /admin/reset revient a ces 20 magasins.
 */
public final class StoreRepository {

    static final List<String> SEED_CITIES = List.of(
            "Nantes", "Saint-Herblain", "Rennes", "Angers", "Paris", "Lyon", "Marseille", "Toulouse",
            "Bordeaux", "Lille", "Strasbourg", "Montpellier", "Nice", "Brest", "Tours", "Le Mans",
            "La Rochelle", "Grenoble", "Dijon", "Caen");

    private final Map<Long, Store> stores = new ConcurrentSkipListMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public StoreRepository() {
        seed();
    }

    public Store insert(String name, String city) {
        long id = sequence.incrementAndGet();
        Store store = new Store(id, name, city);
        stores.put(id, store);
        return store;
    }

    public Optional<Store> findById(long id) {
        return Optional.ofNullable(stores.get(id));
    }

    public List<Store> all() {
        return List.copyOf(stores.values());
    }

    public int count() {
        return stores.size();
    }

    /** Vide la table et remet les 20 magasins de depart. */
    public void reset() {
        stores.clear();
        sequence.set(0);
        seed();
    }

    private void seed() {
        for (String city : SEED_CITIES) {
            insert("SlowShop " + city, city);
        }
    }
}
