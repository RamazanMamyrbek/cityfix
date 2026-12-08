package com.cityfix.backend.auth.security;

import com.cityfix.backend.auth.config.JwtProperties;
import com.cityfix.backend.users.entity.Role;
import com.cityfix.backend.users.entity.User;
import java.lang.reflect.Field;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String VALID_SECRET = "cityfix-unit-test-secret-key-at-least-32-bytes";

    @Test
    void generatesAndParsesValidToken() throws Exception {
        JwtService jwtService = new JwtService(new JwtProperties(VALID_SECRET, 3600));
        User user = new User("Amina", "amina@cityfix.local", "hashed", Role.CITIZEN);
        Field idField = User.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(user, 7L);

        String token = jwtService.generateToken(user);
        Optional<AuthenticatedUser> parsed = jwtService.parseToken(token);

        assertThat(parsed).isPresent();
        assertThat(parsed.get().id()).isEqualTo(7L);
        assertThat(parsed.get().email()).isEqualTo("amina@cityfix.local");
        assertThat(parsed.get().role()).isEqualTo(Role.CITIZEN);
    }

    @Test
    void rejectsShortSecretAndTamperedToken() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties("short-secret", 3600)))
                .isInstanceOf(IllegalStateException.class);

        JwtService jwtService = new JwtService(new JwtProperties(VALID_SECRET, 3600));
        assertThat(jwtService.parseToken("invalid.token.value")).isEmpty();
    }
}
