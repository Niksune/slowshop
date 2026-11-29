package fr.formation.slowshop.report;

import fr.formation.slowshop.config.LabSettings;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * GOULOT : memoire / ramasse-miettes.
 * <p>
 * Chaque appel charge reportAllocationMb Mo de "donnees" en memoire avant de
 * les agreger (comme un rapport qui fait un findAll() au lieu d'un GROUP BY).
 * Seul, c'est rapide. Avec 50 appels simultanes et un tas de 512 Mo, le GC
 * s'emballe : temps de reponse en dents de scie, pauses qui touchent aussi les
 * autres endpoints, voire OutOfMemoryError (500).
 */
@RestController
public class ReportController {

    private static final int LONGS_PER_MB = 1024 * 1024 / Long.BYTES;

    private final LabSettings settings;

    public ReportController(LabSettings settings) {
        this.settings = settings;
    }

    @GetMapping("/api/reports/sales")
    public SalesReport sales() {
        int mb = Math.max(1, settings.getReportAllocationMb());
        ThreadLocalRandom random = ThreadLocalRandom.current();

        List<long[]> rows = new ArrayList<>(mb);
        for (int c = 0; c < mb; c++) {
            long[] chunk = new long[LONGS_PER_MB];
            for (int i = 0; i < chunk.length; i++) {
                chunk[i] = random.nextInt(1000);
            }
            rows.add(chunk);
        }

        long[] monthlyTotals = new long[12];
        for (long[] chunk : rows) {
            for (int i = 0; i < chunk.length; i++) {
                monthlyTotals[i % 12] += chunk[i];
            }
        }
        return new SalesReport(Instant.now(), mb, monthlyTotals);
    }

    public record SalesReport(Instant generatedAt, int loadedMb, long[] monthlyTotals) {
    }
}
