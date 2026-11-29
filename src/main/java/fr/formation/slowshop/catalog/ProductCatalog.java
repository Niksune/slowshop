package fr.formation.slowshop.catalog;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Catalogue genere au demarrage, de facon deterministe (graine fixe) :
 * le produit 42 est toujours le meme, ce qui facilite l'ecriture des checks
 * et des feeders. Ids de 1 a {@code size}.
 */
public final class ProductCatalog {

    private static final String[] ADJECTIVES = {
            "Robuste", "Compact", "Leger", "Premium", "Eco", "Ultra", "Classique", "Pro",
            "Mini", "Maxi", "Silencieux", "Rapide", "Elegant", "Solide", "Vintage", "Connecte"};
    private static final String[] NOUNS = {
            "Clavier", "Souris", "Ecran", "Casque", "Lampe", "Chaise", "Bureau", "Cafetiere",
            "Bouilloire", "Sac", "Gourde", "Enceinte", "Montre", "Velo", "Tapis", "Theiere",
            "Imprimante", "Routeur", "Disque", "Chargeur", "Camera", "Ventilateur", "Plaid", "Poele"};
    private static final String[] BRANDS = {
            "Ligerio", "Nantek", "Erdre", "Atlantis", "Goulaine", "Loirelec", "Bretech", "Cholet&Co"};
    private static final String[] CATEGORIES = {
            "informatique", "maison", "cuisine", "sport", "audio", "bureau"};
    private static final String LOREM =
            "Produit de qualite concu pour durer. Livre avec notice et garantie deux ans. "
          + "Ideal pour un usage quotidien a la maison comme au bureau. Emballage recyclable. ";

    private final List<Product> products;
    private final List<String> names;

    public ProductCatalog(int size) {
        Random random = new Random(42);
        List<Product> list = new ArrayList<>(size);
        List<String> nameList = new ArrayList<>(size);
        for (int i = 1; i <= size; i++) {
            String noun = NOUNS[random.nextInt(NOUNS.length)];
            String adjective = ADJECTIVES[random.nextInt(ADJECTIVES.length)];
            String brand = BRANDS[random.nextInt(BRANDS.length)];
            String name = noun + " " + adjective + " " + brand + " " + (100 + random.nextInt(900));
            BigDecimal price = BigDecimal.valueOf(5 + random.nextDouble() * 495).setScale(2, RoundingMode.HALF_UP);
            String description = name + ". " + LOREM.repeat(1 + random.nextInt(2));
            list.add(new Product(i, name, brand, CATEGORIES[random.nextInt(CATEGORIES.length)],
                    price, random.nextInt(200), description));
            nameList.add(name);
        }
        this.products = Collections.unmodifiableList(list);
        this.names = Collections.unmodifiableList(nameList);
    }

    public int size() {
        return products.size();
    }

    public List<Product> all() {
        return products;
    }

    /** Noms des produits, dans le meme ordre que {@link #all()}. */
    public List<String> names() {
        return names;
    }

    /** Acces direct, instantane (c'est le controleur qui simule la lenteur de la "base"). */
    public Optional<Product> findById(long id) {
        if (id < 1 || id > products.size()) {
            return Optional.empty();
        }
        return Optional.of(products.get((int) id - 1));
    }

    public List<Product> page(int page, int size) {
        int from = Math.min(page * size, products.size());
        int to = Math.min(from + size, products.size());
        return products.subList(from, to);
    }
}
