package fr.formation.slowshop.bottleneck;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * GOULOT : recherche floue naive, purement CPU.
 * <p>
 * Pour chaque produit, on calcule la distance de Levenshtein entre la requete
 * et chaque mot du nom : O(nb produits x longueur des mots x longueur requete).
 * Aucune attente d'I/O : le debit maximal est borne par le nombre de coeurs.
 * Ajouter des threads Tomcat n'y change rien, au contraire.
 */
public final class FuzzySearch {

    private FuzzySearch() {
    }

    /** Resultat d'une recherche : index dans la liste d'origine + distance (plus petit = meilleur). */
    public record Hit(int index, int distance) {
    }

    public static List<Hit> search(List<String> names, String query, int passes, int limit) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        int[] best = new int[names.size()];
        // Plusieurs passes identiques = cout CPU reglable (searchCostFactor)
        for (int pass = 0; pass < Math.max(1, passes); pass++) {
            for (int i = 0; i < names.size(); i++) {
                best[i] = bestWordDistance(names.get(i), q);
            }
        }
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < best.length; i++) {
            hits.add(new Hit(i, best[i]));
        }
        hits.sort(Comparator.comparingInt(Hit::distance).thenComparingInt(Hit::index));
        return hits.subList(0, Math.min(limit, hits.size()));
    }

    private static int bestWordDistance(String name, String q) {
        int best = Integer.MAX_VALUE;
        for (String word : name.toLowerCase(Locale.ROOT).split(" ")) {
            best = Math.min(best, levenshtein(word, q));
        }
        return best;
    }

    static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] curr = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            curr[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] tmp = prev;
            prev = curr;
            curr = tmp;
        }
        return prev[b.length()];
    }
}
