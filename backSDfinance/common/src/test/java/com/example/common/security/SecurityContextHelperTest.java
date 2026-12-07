package com.example.common.security;

import com.example.common.model.UserRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityContextHelperTest {

    private final SecurityContextHelper helper = new SecurityContextHelper();

    private static void loginAs(UserRole role, List<Long> groupeIds) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "utilisateur", null, List.of(new SimpleGrantedAuthority(role.name())));
        auth.setDetails(Map.of("groupeIds", groupeIds));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void lAdminNAccedeAAucuneDonneeMetier() {
        loginAs(UserRole.ADMIN, List.of(1L));
        assertThat(helper.hasAccessToGroup(1L)).isFalse();
        assertThatThrownBy(helper::requireNotAdmin).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void leLeaderAccedeATousLesGroupes() {
        loginAs(UserRole.LEADER, List.of());
        assertThat(helper.isLeader()).isTrue();
        assertThat(helper.hasAccessToGroup(42L)).isTrue();
    }

    @Test
    void unPresidentNAccedeQuASesGroupes() {
        loginAs(UserRole.PRESIDENT, List.of(1L, 2L));
        assertThat(helper.getCurrentGroupIds()).containsExactly(1L, 2L);
        assertThat(helper.hasAccessToGroup(2L)).isTrue();
        assertThat(helper.hasAccessToGroup(3L)).isFalse();
        assertThatThrownBy(() -> helper.requireGroupeAccess(3L)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void unCompteSansGroupeNAccedeAAucunGroupe() {
        for (UserRole role : List.of(UserRole.PRESIDENT, UserRole.TRESORIER_CAISSIER, UserRole.MEMBRE)) {
            loginAs(role, List.of());
            assertThat(helper.hasAccessToGroup(1L)).as(role.name()).isFalse();
            assertThatThrownBy(() -> helper.requireGroupeAccess(1L)).isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    void sansAuthentificationAucunGroupe() {
        assertThat(helper.hasAccessToGroup(1L)).isFalse();
    }

    @Test
    void requireRoleExigeLeRoleExact() {
        loginAs(UserRole.TRESORIER_CAISSIER, List.of(1L));
        assertThat(helper.getCurrentRole()).isEqualTo(UserRole.TRESORIER_CAISSIER);
        assertThatThrownBy(() -> helper.requireRole(UserRole.PRESIDENT)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void sansAuthentificationAucunRole() {
        assertThat(helper.getCurrentRole()).isNull();
        assertThat(helper.getCurrentGroupIds()).isEmpty();
    }
}
