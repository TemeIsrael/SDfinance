package com.example.common.util;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {

    private static final String SECRET = "un-secret-de-test-suffisamment-long-pour-hs256";

    private static JwtUtil jwtUtil(String secret) {
        MockEnvironment env = new MockEnvironment();
        if (secret != null) {
            env.setProperty("jwt.secret", secret);
        }
        return new JwtUtil(env);
    }

    @Test
    void refuseDeDemarrerSansSecret() {
        assertThatThrownBy(() -> jwtUtil(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> jwtUtil("   ")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void refuseUnSecretTropCourt() {
        assertThatThrownBy(() -> jwtUtil("trop-court"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32");
    }

    @Test
    void unJetonGenereRestitueSesInformations() {
        JwtUtil util = jwtUtil(SECRET);
        String token = util.generateToken("Jean Dupont", "PRESIDENT", List.of(1L, 3L));

        assertThat(util.validateToken(token)).isTrue();
        assertThat(util.getUsernameFromToken(token)).isEqualTo("Jean Dupont");
        assertThat(util.getRoleFromToken(token)).isEqualTo("PRESIDENT");
        assertThat(util.getGroupeIdsFromToken(token)).containsExactly(1L, 3L);
    }

    @Test
    void unJetonSigneAvecUnAutreSecretEstRejete() {
        String token = jwtUtil("un-autre-secret-tout-aussi-long-que-le-premier").generateToken("x", "MEMBRE", List.of());
        assertThat(jwtUtil(SECRET).validateToken(token)).isFalse();
        assertThat(jwtUtil(SECRET).validateToken("pas.un.jeton")).isFalse();
    }
}
