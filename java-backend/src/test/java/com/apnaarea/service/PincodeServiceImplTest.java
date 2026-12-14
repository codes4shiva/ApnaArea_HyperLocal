package com.apnaarea.service;

import com.apnaarea.domain.Pincode;
import com.apnaarea.dto.PincodeDtos;
import com.apnaarea.exception.PincodeServiceException;
import com.apnaarea.repository.PincodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PincodeServiceImplTest {

    @Mock
    private PincodeRepository pincodeRepository;

    @Mock
    private RestClient mockPrimaryClient;

    @Mock
    private RestClient mockSecondaryClient;

    private PincodeServiceImpl service;

    @BeforeEach
    void setUp() {
        // Inject mock RestClient instances to avoid real HTTP calls
        service = new PincodeServiceImpl(pincodeRepository, mockPrimaryClient, mockSecondaryClient);
    }

    // ── format validation ────────────────────────────────────────────────────

    @Test
    void lookup_invalidFormat_null_throws() {
        assertThatThrownBy(() -> service.lookup(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid pincode format");
    }

    @Test
    void lookup_invalidFormat_blank_throws() {
        assertThatThrownBy(() -> service.lookup("  "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lookup_invalidFormat_letters_throws() {
        assertThatThrownBy(() -> service.lookup("ABCDEF"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lookup_invalidFormat_startsWithZero_throws() {
        assertThatThrownBy(() -> service.lookup("011000"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lookup_invalidFormat_fiveDigits_throws() {
        assertThatThrownBy(() -> service.lookup("56001"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ── cache hit ────────────────────────────────────────────────────────────

    @Test
    void lookup_freshCacheHit_returnsCachedTrue_andDoesNotSave() throws PincodeServiceException {
        Pincode cached = Pincode.builder()
                .pincode("110001")
                .area("Connaught Place")
                .district("New Delhi")
                .state("Delhi")
                .lat(new BigDecimal("28.63300000"))
                .lon(new BigDecimal("77.21960000"))
                .fetchedAt(Instant.now())   // just fetched → fresh
                .build();

        when(pincodeRepository.findById("110001")).thenReturn(Optional.of(cached));

        PincodeDtos.PincodeResponse response = service.lookup("110001");

        assertThat(response.getPincode()).isEqualTo("110001");
        assertThat(response.getArea()).isEqualTo("Connaught Place");
        assertThat(response.getDistrict()).isEqualTo("New Delhi");
        assertThat(response.getState()).isEqualTo("Delhi");
        assertThat(response.isCached()).isTrue();

        verify(pincodeRepository, never()).save(any());
    }

    // ── no cache + API unreachable ────────────────────────────────────────────

    @Test
    void lookup_noCache_apiUnreachable_throwsPincodeServiceException() {
        when(pincodeRepository.findById("560001")).thenReturn(Optional.empty());

        // Setup primary client chain to fail on body() call
        RestClient.RequestHeadersUriSpec<?> primaryUriSpec = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.RequestHeadersSpec<?> primaryHeadersSpec = mock(RestClient.RequestHeadersSpec.class);
        RestClient.ResponseSpec primaryResponseSpec = mock(RestClient.ResponseSpec.class);

        //noinspection unchecked
        when(mockPrimaryClient.get()).thenReturn((RestClient.RequestHeadersUriSpec) primaryUriSpec);
        //noinspection unchecked
        when(primaryUriSpec.uri(anyString())).thenReturn((RestClient.RequestHeadersSpec) primaryHeadersSpec);
        when(primaryHeadersSpec.retrieve()).thenReturn(primaryResponseSpec);
        when(primaryResponseSpec.body(List.class))
                .thenThrow(new RestClientException("Connection refused"));

        // Setup secondary client chain to fail on body() call
        RestClient.RequestHeadersUriSpec<?> secondaryUriSpec = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.RequestHeadersSpec<?> secondaryHeadersSpec = mock(RestClient.RequestHeadersSpec.class);
        RestClient.ResponseSpec secondaryResponseSpec = mock(RestClient.ResponseSpec.class);

        //noinspection unchecked
        when(mockSecondaryClient.get()).thenReturn((RestClient.RequestHeadersUriSpec) secondaryUriSpec);
        //noinspection unchecked
        when(secondaryUriSpec.uri(anyString())).thenReturn((RestClient.RequestHeadersSpec) secondaryHeadersSpec);
        when(secondaryHeadersSpec.retrieve()).thenReturn(secondaryResponseSpec);
        when(secondaryResponseSpec.body(List.class))
                .thenThrow(new RestClientException("Connection refused"));

        // Service should throw PincodeServiceException after exhausting retries on both APIs
        assertThatThrownBy(() -> service.lookup("560001"))
                .isInstanceOf(PincodeServiceException.class)
                .hasMessageContaining("temporarily unavailable");
    }

    // ── stale cache + API unreachable ────────────────────────────────────────

    @Test
    void lookup_staleCache_apiUnreachable_returnsStaleAsCached() throws PincodeServiceException {
        // fetchedAt far in the past → stale (beyond 30-day TTL)
        Pincode stale = Pincode.builder()
                .pincode("400001")
                .area("Fort")
                .district("Mumbai")
                .state("Maharashtra")
                .fetchedAt(Instant.now().minusSeconds(60L * 24 * 60 * 60)) // 60 days ago
                .build();

        when(pincodeRepository.findById("400001")).thenReturn(Optional.of(stale));

        // Setup primary client chain to throw exception
        RestClient.RequestHeadersUriSpec<?> primaryUriSpec = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.RequestHeadersSpec<?> primaryHeadersSpec = mock(RestClient.RequestHeadersSpec.class);
        RestClient.ResponseSpec primaryResponseSpec = mock(RestClient.ResponseSpec.class);

        //noinspection unchecked
        when(mockPrimaryClient.get()).thenReturn((RestClient.RequestHeadersUriSpec) primaryUriSpec);
        //noinspection unchecked
        when(primaryUriSpec.uri(anyString())).thenReturn((RestClient.RequestHeadersSpec) primaryHeadersSpec);
        when(primaryHeadersSpec.retrieve()).thenReturn(primaryResponseSpec);
        when(primaryResponseSpec.body(List.class))
                .thenThrow(new RestClientException("Connection timeout"));

        // Setup secondary client chain to throw exception
        RestClient.RequestHeadersUriSpec<?> secondaryUriSpec = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.RequestHeadersSpec<?> secondaryHeadersSpec = mock(RestClient.RequestHeadersSpec.class);
        RestClient.ResponseSpec secondaryResponseSpec = mock(RestClient.ResponseSpec.class);

        //noinspection unchecked
        when(mockSecondaryClient.get()).thenReturn((RestClient.RequestHeadersUriSpec) secondaryUriSpec);
        //noinspection unchecked
        when(secondaryUriSpec.uri(anyString())).thenReturn((RestClient.RequestHeadersSpec) secondaryHeadersSpec);
        when(secondaryHeadersSpec.retrieve()).thenReturn(secondaryResponseSpec);
        when(secondaryResponseSpec.body(List.class))
                .thenThrow(new RestClientException("Connection timeout"));

        // Service should fall back to stale cache when upstream is down
        PincodeDtos.PincodeResponse response = service.lookup("400001");

        assertThat(response.getPincode()).isEqualTo("400001");
        assertThat(response.getArea()).isEqualTo("Fort");
        assertThat(response.getDistrict()).isEqualTo("Mumbai");
        assertThat(response.getState()).isEqualTo("Maharashtra");
        assertThat(response.isCached()).isTrue();

        verify(pincodeRepository, never()).save(any());
    }
}
