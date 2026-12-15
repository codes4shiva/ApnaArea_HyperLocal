package com.apnaarea.service;

import com.apnaarea.domain.Pincode;
import com.apnaarea.dto.PincodeDtos;
import com.apnaarea.exception.PincodeServiceException;
import com.apnaarea.repository.PincodeRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.beans.factory.annotation.Autowired;
import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
@Transactional
@Slf4j
public class PincodeServiceImpl implements PincodeService {

    private static final Pattern PINCODE_PATTERN = Pattern.compile("^[1-9][0-9]{5}$");
    /** Re-fetch cached pincodes older than 30 days. */
    private static final Duration CACHE_TTL = Duration.ofDays(30);

    private static final String POSTAL_API_PRIMARY   = "https://api.postalpincode.in/pincode/";
    private static final String POSTAL_API_SECONDARY = "https://api.zippopotam.us/IN/";

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration READ_TIMEOUT    = Duration.ofSeconds(10);

    private static final int MAX_RETRIES = 2;
    private static final long RETRY_DELAY_MS = 500L;

    private final PincodeRepository pincodeRepository;
    private final RestClient primaryClient;
    private final RestClient secondaryClient;

    @Autowired
public PincodeServiceImpl(PincodeRepository pincodeRepository) {
    this(pincodeRepository, createDefaultPrimaryClient(), createDefaultSecondaryClient());
}

    /**
     * Constructor for injection of custom RestClient instances (for testing).
     */
    PincodeServiceImpl(PincodeRepository pincodeRepository, RestClient primaryClient, RestClient secondaryClient) {
        this.pincodeRepository = pincodeRepository;
        this.primaryClient = primaryClient;
        this.secondaryClient = secondaryClient;
    }

    private static RestClient createDefaultPrimaryClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(CONNECT_TIMEOUT)
                .build();

        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(READ_TIMEOUT);

        return RestClient.builder()
                .requestFactory(factory)
                .baseUrl(POSTAL_API_PRIMARY)
                .defaultHeader("Accept", "application/json")
                .defaultHeader("User-Agent", "ApnaArea-Backend/1.0")
                .build();
    }

    private static RestClient createDefaultSecondaryClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(CONNECT_TIMEOUT)
                .build();

        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(READ_TIMEOUT);

        return RestClient.builder()
                .requestFactory(factory)
                .baseUrl(POSTAL_API_SECONDARY)
                .defaultHeader("Accept", "application/json")
                .defaultHeader("User-Agent", "ApnaArea-Backend/1.0")
                .build();
    }

    @Override
    @Transactional
    public PincodeDtos.PincodeResponse lookup(String pincode) throws PincodeServiceException {
        if (pincode == null || !PINCODE_PATTERN.matcher(pincode.trim()).matches()) {
            throw new IllegalArgumentException("Invalid pincode format. Must be a 6-digit Indian pincode.");
        }
        String normalized = pincode.trim();

        // Serve from cache if fresh enough
        Optional<Pincode> cached = pincodeRepository.findById(normalized);
        if (cached.isPresent() && isFresh(cached.get())) {
            return toResponse(cached.get(), true);
        }

        // Try to fetch from upstream with retries
        FetchResult fetched = fetchWithRetries(normalized);
        if (fetched == null) {
            // All retries exhausted; transient failure confirmed.
            if (cached.isPresent()) {
                // Fall back to stale cache.
                log.warn("Upstream pincode APIs unavailable; serving stale cache for pincode {}", normalized);
                return toResponse(cached.get(), true);
            }
            // No cache available; signal upstream outage to client.
            throw new PincodeServiceException(
                    "Could not resolve pincode " + normalized + ": upstream APIs are temporarily unavailable");
        }
        if (!fetched.found()) {
            // Both APIs responded: pincode does not exist.
            throw new IllegalArgumentException("Pincode not found: " + normalized);
        }

        // Success: persist and return
        Pincode p = fetched.pincode();
        if (pincodeRepository.existsById(p.getPincode())) {
            pincodeRepository.deleteById(p.getPincode());
            pincodeRepository.flush();
        }
        pincodeRepository.save(p);
        return toResponse(p, false);
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    /**
     * Wraps the API fetch outcome:
     *   null        → transient failure after all retries
     *   found=false → API responded but pincode does not exist
     *   found=true  → successful fetch; pincode() is populated
     */
    private record FetchResult(boolean found, Pincode pincode) {
        static FetchResult transientFailure() { return null; }
        static FetchResult notFound()          { return new FetchResult(false, null); }
        static FetchResult of(Pincode p)       { return new FetchResult(true, p); }
    }

    /**
     * Attempt to fetch from primary API with retry logic; fall back to secondary API if needed.
     */
    private FetchResult fetchWithRetries(String pincode) {
        // Try primary API with retries
        FetchResult result = fetchWithRetries(pincode, primaryClient, "primary");
        if (result != null) {
            return result;
        }

        // Primary failed after retries; try secondary fallback
        log.info("Primary pincode API exhausted; trying secondary fallback for pincode {}", pincode);
        result = fetchWithRetries(pincode, secondaryClient, "secondary");
        if (result != null) {
            return result;
        }

        // Both exhausted
        return null; // transient failure
    }

    private FetchResult fetchWithRetries(String pincode, RestClient client, String apiName) {
        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            try {
                FetchResult result = fetchFromApi(pincode, client);
                if (result != null) {
                    if (attempt > 0) {
                        log.info("Succeeded on retry {} for {} API, pincode {}", attempt, apiName, pincode);
                    }
                    return result;
                }
                // result == null: transient failure; retry if attempts remain
                if (attempt < MAX_RETRIES) {
                    log.debug("Transient failure from {} API (attempt {}); retrying pincode {}",
                            apiName, attempt + 1, pincode);
                    Thread.sleep(RETRY_DELAY_MS);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("Retry interrupted for {} API, pincode {}", apiName, pincode);
                return null;
            }
        }
        log.warn("All retries exhausted for {} API, pincode {}", apiName, pincode);
        return null; // transient failure
    }

    private boolean isFresh(Pincode p) {
        return p.getFetchedAt() != null &&
                Duration.between(p.getFetchedAt(), Instant.now()).compareTo(CACHE_TTL) < 0;
    }

    @SuppressWarnings("unchecked")
    private FetchResult fetchFromApi(String pincode, RestClient client) {
        try {
            List<Map<String, Object>> response = client.get()
                    .uri(pincode)
                    .retrieve()
                    .body(List.class);

            if (response == null || response.isEmpty()) {
                log.warn("Empty response from pincode API for pincode {}", pincode);
                return null; // transient / unexpected
            }

            Map<String, Object> first = response.get(0);
            String status = (String) first.get("Status");
            if (!"Success".equalsIgnoreCase(status)) {
                log.debug("Pincode API returned status '{}' for pincode {}", status, pincode);
                return FetchResult.notFound();
            }

            List<Map<String, Object>> postOffices = (List<Map<String, Object>>) first.get("PostOffice");
            if (postOffices == null || postOffices.isEmpty()) {
                log.debug("No post offices returned for pincode {}", pincode);
                return FetchResult.notFound();
            }

            Map<String, Object> po = postOffices.get(0);
            return FetchResult.of(Pincode.builder()
                    .pincode(pincode)
                    .area(safeString(po.get("Name")))
                    .district(safeString(po.get("District")))
                    .state(safeString(po.get("State")))
                    .lat(parseBigDecimal(po.get("Latitude")))
                    .lon(parseBigDecimal(po.get("Longitude")))
                    .fetchedAt(Instant.now())
                    .build());

        } catch (RestClientException e) {
            // Covers RST_STREAM, connection reset, timeout, 4xx/5xx mapped to exceptions
            log.warn("Transient API error for pincode {}: {}", pincode, e.getClass().getSimpleName());
            return null; // transient failure
        } catch (Exception e) {
            log.error("Unexpected error fetching pincode {}", pincode, e);
            return null; // transient failure
        }
    }

    private String safeString(Object value) {
        if (value == null) return null;
        String s = value.toString().trim();
        return s.isEmpty() || "NA".equalsIgnoreCase(s) ? null : s;
    }

    private BigDecimal parseBigDecimal(Object value) {
        if (value == null) return null;
        try {
            String s = value.toString().trim();
            if (s.isEmpty() || "NA".equalsIgnoreCase(s)) return null;
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private PincodeDtos.PincodeResponse toResponse(Pincode p, boolean cached) {
        return PincodeDtos.PincodeResponse.builder()
                .pincode(p.getPincode())
                .area(p.getArea())
                .district(p.getDistrict())
                .state(p.getState())
                .lat(p.getLat())
                .lon(p.getLon())
                .cached(cached)
                .build();
    }
}
