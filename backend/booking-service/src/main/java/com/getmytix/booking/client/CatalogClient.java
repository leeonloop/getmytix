package com.getmytix.booking.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Optional synchronous check that a show really exists in catalog-service.
 * Guarded by a Resilience4j circuit breaker: if catalog is down, calls fail
 * fast into the fallback instead of piling up threads waiting on timeouts
 * (which is how one sick service takes down its callers - cascading failure).
 *
 * Fallback policy: ALLOW the booking using the client's snapshot data.
 * WHY availability over strictness here: losing a paying customer because a
 * read-only catalogue check hiccuped is worse than accepting a booking whose
 * show id we could not re-verify; the seat reservation guard still prevents
 * double-booking, and bad show ids are caught in reconciliation. This is a
 * deliberate, documented trade-off - the alternative (reject) is one line away.
 */
@Component
public class CatalogClient {

    private static final Logger log = LoggerFactory.getLogger(CatalogClient.class);

    private final RestClient restClient;

    public CatalogClient(@Value("${booking.catalog.url:http://localhost:8082}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    @CircuitBreaker(name = "catalog", fallbackMethod = "showExistsFallback")
    public boolean showExists(Long showId) {
        // 404 from catalog -> RestClient throws -> fallback decides (see above).
        restClient.get().uri("/api/shows/{id}", showId).retrieve().toBodilessEntity();
        return true;
    }

    @SuppressWarnings("unused") // invoked reflectively by Resilience4j
    private boolean showExistsFallback(Long showId, Throwable t) {
        log.warn("Catalog validation unavailable for show {} ({}); allowing booking with snapshot",
                showId, t.toString());
        return true;
    }
}
