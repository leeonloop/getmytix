package com.getmytix.common;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/** JWT round-trip + tamper detection: the security foundation of every service. */
class JwtUtilTest {

    private final JwtUtil jwt = new JwtUtil("test-secret-that-is-long-enough-for-hs256!!", 24);

    @Test
    void generatedTokenParsesBackWithClaims() {
        String token = jwt.generateToken(42L, "a@b.in", Role.ADMIN);
        var claims = jwt.parse(token);
        assertThat(claims.getSubject()).isEqualTo("42");
        assertThat(claims.get("email", String.class)).isEqualTo("a@b.in");
        assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwt.generateToken(1L, "a@b.in", Role.USER);
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThatThrownBy(() -> jwt.parse(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithDifferentSecretIsRejected() {
        JwtUtil other = new JwtUtil("a-completely-different-secret-key-here!!!", 24);
        String token = other.generateToken(1L, "a@b.in", Role.USER);
        assertThatThrownBy(() -> jwt.parse(token)).isInstanceOf(JwtException.class);
    }
}
