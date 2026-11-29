package com.fleet.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class JwtFilterTest {

    private JwtFilter jwtFilter;
    private static final String SECRET = "FleetLifecycleSecretKeyForJWTAuthentication2026";
    private static final SecretKey KEY = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));

    @BeforeEach
    void setUp() {
        jwtFilter = new JwtFilter();
    }

    private String generateTestToken(String username, String role) {
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60000))
                .signWith(KEY)
                .compact();
    }

    @Test
    @DisplayName("Should allow OPTIONS preflight requests without authentication")
    void shouldAllowOptionsRequests() {
        MockServerHttpRequest request = MockServerHttpRequest.method(HttpMethod.OPTIONS, "/api/vehicles").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean filterChainExecuted = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            filterChainExecuted.set(true);
            return Mono.empty();
        };

        jwtFilter.filter(exchange, chain).block();

        assertThat(filterChainExecuted.get()).isTrue();
    }

    @Test
    @DisplayName("Should bypass public registration and login paths")
    void shouldBypassPublicEndpoints() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/users/login").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean filterChainExecuted = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            filterChainExecuted.set(true);
            return Mono.empty();
        };

        jwtFilter.filter(exchange, chain).block();

        assertThat(filterChainExecuted.get()).isTrue();
    }

    @Test
    @DisplayName("Should return 401 Unauthorized for protected endpoints without token")
    void shouldRejectRequestWithoutToken() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/vehicles").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean filterChainExecuted = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            filterChainExecuted.set(true);
            return Mono.empty();
        };

        jwtFilter.filter(exchange, chain).block();

        assertThat(filterChainExecuted.get()).isFalse();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("Should accept valid token and forward identity headers downstream")
    void shouldAcceptValidTokenAndInjectHeaders() {
        String token = generateTestToken("fleetmanager1", "ADMIN");
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/bookings")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean filterChainExecuted = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            filterChainExecuted.set(true);
            assertThat(ex.getRequest().getHeaders().getFirst("X-User-Username")).isEqualTo("fleetmanager1");
            assertThat(ex.getRequest().getHeaders().getFirst("X-User-Role")).isEqualTo("ADMIN");
            return Mono.empty();
        };

        jwtFilter.filter(exchange, chain).block();

        assertThat(filterChainExecuted.get()).isTrue();
    }

    @Test
    @DisplayName("Should return 401 Unauthorized for tampered or invalid token")
    void shouldRejectTamperedToken() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/vehicles")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.token.payload")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean filterChainExecuted = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            filterChainExecuted.set(true);
            return Mono.empty();
        };

        jwtFilter.filter(exchange, chain).block();

        assertThat(filterChainExecuted.get()).isFalse();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
