package com.example.messaging.client;

import com.example.common.internal.InternalApiGuard;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/** Annuaire des comptes (auth-service, API interne protégée par INTERNAL_API_TOKEN). */
@Component
public class AuthDirectoryClient {

    public record Account(String username, String role) {
    }

    private final RestClient authService;

    public AuthDirectoryClient(@Value("${services.auth-url}") String authUrl,
                               @Value("${internal.api-token:}") String internalToken) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3_000);
        factory.setReadTimeout(10_000);
        this.authService = RestClient.builder()
                .baseUrl(authUrl)
                .requestFactory(factory)
                .defaultHeader(InternalApiGuard.HEADER, internalToken)
                .build();
    }

    /** Comptes actifs, triés par nom. */
    public List<Account> activeAccounts() {
        List<Account> accounts = authService.get()
                .uri("/internal/users")
                .retrieve()
                .body(new ParameterizedTypeReference<List<Account>>() {});
        return accounts == null ? List.of() : accounts;
    }
}
