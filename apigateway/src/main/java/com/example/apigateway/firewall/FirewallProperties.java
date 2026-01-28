package com.example.apigateway.firewall;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@ConfigurationProperties(prefix = "firewall")
@Data
public class FirewallProperties {

    /**
     * Firewall genel aç/kapa anahtarı.
     */
    private boolean enabled = true;

    /**
     * Tamamen engellenen path prefix'leri.
     * Örn: /api/internal, /api/admin
     */
    private List<String> blockedPaths = new ArrayList<>();

    /**
     * JWT claim bazlı erişim kontrolü:
     * Örn: claimName=role, allowedClaimValues=[WALLET_READ, WALLET_WRITE]
     */
    private String jwtClaimName;
    private List<String> allowedClaimValues = new ArrayList<>();
}

