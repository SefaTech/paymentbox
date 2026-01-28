package com.example.apigateway.firewall;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class IpFirewallFilter implements GlobalFilter, Ordered {

    private final FirewallProperties firewallProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!firewallProperties.isEnabled()) {
            return chain.filter(exchange);
        }

        String path = exchange.getRequest().getPath().value();

        // Path bazlı bloklama
        boolean blockedPath = firewallProperties.getBlockedPaths().stream()
                .anyMatch(path::startsWith);
        if (blockedPath) {
            log.warn("Blocked path access: {}", path);
            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
            return exchange.getResponse().setComplete();
        }

        // JWT claim bazlı kontrol
        if (firewallProperties.getJwtClaimName() != null
                && !firewallProperties.getAllowedClaimValues().isEmpty()) {

            String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");
            String claimValue = extractClaimFromJwt(authHeader, firewallProperties.getJwtClaimName())
                    .orElse(null);

            if (claimValue == null
                    || firewallProperties.getAllowedClaimValues().stream().noneMatch(claimValue::equals)) {
                log.warn("Blocked by JWT claim. path={}, claimName={}, claimValue={}",
                        path, firewallProperties.getJwtClaimName(), claimValue);
                exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                return exchange.getResponse().setComplete();
            }
        }

        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        // Güvenlik kontrolleri erken çalışsın
        return -100;
    }

    /**
     * Demo amaçlı basit bir JWT parse işlemi.
     * Gerçek ortamda mutlaka imza doğrulaması yapılmalıdır!
     */
    private Optional<String> extractClaimFromJwt(String authorizationHeader, String claimName) {
        try {
            if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
                return Optional.empty();
            }
            String token = authorizationHeader.substring(7);
            String[] parts = token.split("\\.");
            if (parts.length < 2) {
                return Optional.empty();
            }

            byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
            String json = new String(decoded, StandardCharsets.UTF_8);
            JsonNode node = objectMapper.readTree(json);
            JsonNode claimNode = node.get(claimName);
            if (claimNode == null || claimNode.isNull()) {
                return Optional.empty();
            }
            return Optional.of(claimNode.asText());
        } catch (Exception e) {
            log.warn("Failed to parse JWT: {}", e.getMessage());
            return Optional.empty();
        }
    }
}

