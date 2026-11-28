package com.example.finance.client;

import com.example.common.internal.InternalApiGuard;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Appels de service à service (API {@code /internal/**}, authentifiée par INTERNAL_API_TOKEN).
 * Ces URL ne passent pas par Nginx : elles ne sont joignables qu'à l'intérieur du réseau Docker.
 */
@Component
public class InternalServicesClient {

    /** Fiche membre agrégée par groupe */
    public record GroupCount(Long groupeId, Long nombreMembres) {
    }

    /** Leader destinataire du rapport mensuel */
    public record LeaderContact(String username, String email) {
    }

    private final RestClient memberService;
    private final RestClient authService;

    public InternalServicesClient(@Value("${services.member-url}") String memberUrl,
                                  @Value("${services.auth-url}") String authUrl,
                                  @Value("${internal.api-token:}") String internalToken) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(3_000);
        requestFactory.setReadTimeout(10_000);
        this.memberService = build(memberUrl, internalToken, requestFactory);
        this.authService = build(authUrl, internalToken, requestFactory);
    }

    private static RestClient build(String baseUrl, String token, SimpleClientHttpRequestFactory factory) {
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader(InternalApiGuard.HEADER, token)
                .build();
    }

    /** Identifiants des fiches membres rattachées au compte {@code username}. */
    public List<Long> memberIdsOfAccount(String username) {
        List<Long> ids = memberService.get()
                .uri(uri -> uri.path("/internal/members/ids").queryParam("username", username).build())
                .retrieve()
                .body(new ParameterizedTypeReference<List<Long>>() {});
        return ids == null ? List.of() : ids;
    }

    public List<GroupCount> membersSummary() {
        List<GroupCount> counts = memberService.get()
                .uri("/internal/members/summary")
                .retrieve()
                .body(new ParameterizedTypeReference<List<GroupCount>>() {});
        return counts == null ? List.of() : counts;
    }

    public List<LeaderContact> leaders() {
        List<LeaderContact> leaders = authService.get()
                .uri("/internal/users/leaders")
                .retrieve()
                .body(new ParameterizedTypeReference<List<LeaderContact>>() {});
        return leaders == null ? List.of() : leaders;
    }
}
