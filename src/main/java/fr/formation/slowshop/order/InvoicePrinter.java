package fr.formation.slowshop.order;

import fr.formation.slowshop.bottleneck.Pause;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;

/**
 * GOULOT : contention sur un verrou global.
 * <p>
 * Imagine une vieille librairie PDF non thread-safe qu'on a "protegee" avec un
 * synchronized. Une seule facture peut etre generee a la fois, quel que soit le
 * nombre de threads ou de coeurs : debit max = 1000 / invoiceGenerationMs req/s.
 * Les autres threads attendent le verrou... et occupent des threads Tomcat
 * pendant ce temps, ce qui peut finir par affamer les AUTRES endpoints.
 */
public final class InvoicePrinter {

    private final Object pdfLibraryLock = new Object();
    private final AtomicInteger waiting = new AtomicInteger();
    private final LongSupplier generationMs;

    public InvoicePrinter(LongSupplier generationMs) {
        this.generationMs = generationMs;
    }

    public String print(Order order) {
        waiting.incrementAndGet();
        synchronized (pdfLibraryLock) {
            waiting.decrementAndGet();
            Pause.ms(generationMs.getAsLong());
            return render(order);
        }
    }

    private static String render(Order order) {
        StringBuilder sb = new StringBuilder();
        sb.append("FACTURE No F-").append(order.id()).append('\n');
        sb.append("Client : ").append(order.customerId()).append('\n');
        sb.append("Date   : ").append(order.createdAt()).append('\n');
        sb.append("----------------------------------------\n");
        for (Order.OrderLine line : order.lines()) {
            sb.append(line.quantity()).append(" x ").append(line.productName())
              .append(" @ ").append(line.unitPrice()).append(" = ").append(line.lineTotal()).append('\n');
        }
        sb.append("----------------------------------------\n");
        sb.append("TOTAL : ").append(order.total()).append(" EUR\n");
        return sb.toString();
    }

    public int waitingThreads() {
        return waiting.get();
    }
}
