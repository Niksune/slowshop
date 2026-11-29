package fr.formation.slowshop.config;

/**
 * Tous les reglages des goulots d'etranglement.
 * <p>
 * Lie au prefixe "slowshop" de application.yml (voir {@link LabConfig}) et
 * modifiable a chaud via PATCH /admin/config. Les champs sont volatile car ils
 * sont lus par les threads de requete pendant qu'un PATCH peut les modifier.
 */
public class LabSettings {

    // --- Catalogue (lu au demarrage uniquement) ---
    private volatile int catalogSize = 5000;

    // --- GET /api/products/{id} : cache devant une base lente ---
    private volatile long productDbLatencyMs = 300;
    private volatile int productCacheSize = 100;
    private volatile long productCacheTtlSeconds = 60;

    // --- GET /api/products/search : CPU ---
    private volatile int searchCostFactor = 10;

    // --- POST /api/orders : pool de connexions ---
    private volatile int orderPoolSize = 5;
    private volatile long orderHoldMs = 150;
    private volatile long orderPoolTimeoutMs = 2000;

    // --- GET /api/orders/{id}/invoice : verrou global ---
    private volatile long invoiceGenerationMs = 100;

    // --- GET /api/customers/{id}/recommendations : scan O(n) ---
    private volatile long recoBaseMs = 20;
    private volatile long recoMicrosPerOrder = 200;

    // --- GET /api/shipping/quote : longue traine ---
    private volatile long shippingMinMs = 50;
    private volatile long shippingMaxMs = 120;
    private volatile double shippingSlowRate = 0.09;
    private volatile long shippingSlowMs = 600;
    private volatile double shippingVerySlowRate = 0.01;
    private volatile long shippingVerySlowMs = 3000;
    private volatile double shippingErrorRate = 0.02;

    // --- POST /api/payments : rate limiting ---
    private volatile double paymentRatePerSecond = 20;
    private volatile double paymentBurst = 20;
    private volatile long paymentLatencyMs = 80;

    // --- GET /api/reports/sales : memoire / GC ---
    private volatile int reportAllocationMb = 10;

    // --- POST /api/tracking : fuite memoire ---
    private volatile int trackingLeakKb = 10;

    // --- POST /api/auth/login : authentification (v3) ---
    private volatile long loginLatencyMs = 50;
    private volatile long tokenTtlSeconds = 900;

    // --- POST /api/products/{id}/reviews : upload multipart (v3) ---
    private volatile long reviewProcessingMs = 30;

    public int getCatalogSize() { return catalogSize; }
    public void setCatalogSize(int catalogSize) { this.catalogSize = catalogSize; }

    public long getProductDbLatencyMs() { return productDbLatencyMs; }
    public void setProductDbLatencyMs(long v) { this.productDbLatencyMs = v; }

    public int getProductCacheSize() { return productCacheSize; }
    public void setProductCacheSize(int v) { this.productCacheSize = v; }

    public long getProductCacheTtlSeconds() { return productCacheTtlSeconds; }
    public void setProductCacheTtlSeconds(long v) { this.productCacheTtlSeconds = v; }

    public int getSearchCostFactor() { return searchCostFactor; }
    public void setSearchCostFactor(int v) { this.searchCostFactor = v; }

    public int getOrderPoolSize() { return orderPoolSize; }
    public void setOrderPoolSize(int v) { this.orderPoolSize = v; }

    public long getOrderHoldMs() { return orderHoldMs; }
    public void setOrderHoldMs(long v) { this.orderHoldMs = v; }

    public long getOrderPoolTimeoutMs() { return orderPoolTimeoutMs; }
    public void setOrderPoolTimeoutMs(long v) { this.orderPoolTimeoutMs = v; }

    public long getInvoiceGenerationMs() { return invoiceGenerationMs; }
    public void setInvoiceGenerationMs(long v) { this.invoiceGenerationMs = v; }

    public long getRecoBaseMs() { return recoBaseMs; }
    public void setRecoBaseMs(long v) { this.recoBaseMs = v; }

    public long getRecoMicrosPerOrder() { return recoMicrosPerOrder; }
    public void setRecoMicrosPerOrder(long v) { this.recoMicrosPerOrder = v; }

    public long getShippingMinMs() { return shippingMinMs; }
    public void setShippingMinMs(long v) { this.shippingMinMs = v; }

    public long getShippingMaxMs() { return shippingMaxMs; }
    public void setShippingMaxMs(long v) { this.shippingMaxMs = v; }

    public double getShippingSlowRate() { return shippingSlowRate; }
    public void setShippingSlowRate(double v) { this.shippingSlowRate = v; }

    public long getShippingSlowMs() { return shippingSlowMs; }
    public void setShippingSlowMs(long v) { this.shippingSlowMs = v; }

    public double getShippingVerySlowRate() { return shippingVerySlowRate; }
    public void setShippingVerySlowRate(double v) { this.shippingVerySlowRate = v; }

    public long getShippingVerySlowMs() { return shippingVerySlowMs; }
    public void setShippingVerySlowMs(long v) { this.shippingVerySlowMs = v; }

    public double getShippingErrorRate() { return shippingErrorRate; }
    public void setShippingErrorRate(double v) { this.shippingErrorRate = v; }

    public double getPaymentRatePerSecond() { return paymentRatePerSecond; }
    public void setPaymentRatePerSecond(double v) { this.paymentRatePerSecond = v; }

    public double getPaymentBurst() { return paymentBurst; }
    public void setPaymentBurst(double v) { this.paymentBurst = v; }

    public long getPaymentLatencyMs() { return paymentLatencyMs; }
    public void setPaymentLatencyMs(long v) { this.paymentLatencyMs = v; }

    public int getReportAllocationMb() { return reportAllocationMb; }
    public void setReportAllocationMb(int v) { this.reportAllocationMb = v; }

    public int getTrackingLeakKb() { return trackingLeakKb; }
    public void setTrackingLeakKb(int v) { this.trackingLeakKb = v; }

    public long getLoginLatencyMs() { return loginLatencyMs; }
    public void setLoginLatencyMs(long v) { this.loginLatencyMs = v; }

    public long getTokenTtlSeconds() { return tokenTtlSeconds; }
    public void setTokenTtlSeconds(long v) { this.tokenTtlSeconds = v; }

    public long getReviewProcessingMs() { return reviewProcessingMs; }
    public void setReviewProcessingMs(long v) { this.reviewProcessingMs = v; }
}
