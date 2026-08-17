package com.roombooking.auth.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import com.roombooking.auth.api.dto.LoginResponse;
import com.roombooking.auth.config.AuthProperties;
import com.roombooking.auth.domain.Role;
import com.roombooking.auth.domain.User;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

class TokenServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-06-01T00:00:00Z");

    private TokenService tokenService;
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair keyPair = generator.generateKeyPair();
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();

        RSAKey rsaKey = new RSAKey.Builder(publicKey).privateKey(privateKey).keyID("test-key").build();
        JWKSource<SecurityContext> jwkSource = new ImmutableJWKSet<>(new JWKSet(rsaKey));
        JwtEncoder jwtEncoder = new NimbusJwtEncoder(jwkSource);

        AuthProperties properties = new AuthProperties(
                new AuthProperties.Jwt(null, null, 24),
                new AuthProperties.BCrypt(10),
                new AuthProperties.Kafka("user-events"));
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);

        tokenService = new TokenService(jwtEncoder, properties, clock);
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(publicKey).build();
        decoder.setJwtValidator(jwt -> OAuth2TokenValidatorResult.success());
        jwtDecoder = decoder;
    }

    @Test
    void issuesTokenWithSubjectEmailRolesAndExpiration() {
        User user = new User("user@example.com", "hash", "Alice", Set.of(Role.USER));
        user.setId(UUID.randomUUID());

        LoginResponse response = tokenService.issueToken(user);

        assertThat(response.expiresAt()).isEqualTo(FIXED_NOW.plus(Duration.ofHours(24)));

        Jwt decoded = jwtDecoder.decode(response.accessToken());
        assertThat(decoded.getSubject()).isEqualTo(user.getId().toString());
        assertThat(decoded.getClaimAsString("email")).isEqualTo("user@example.com");
        assertThat(decoded.getClaimAsStringList("roles")).containsExactly("USER");
        assertThat(decoded.getIssuedAt()).isEqualTo(FIXED_NOW);
        assertThat(decoded.getExpiresAt()).isEqualTo(FIXED_NOW.plus(Duration.ofHours(24)));
        assertThat(decoded.getClaims()).doesNotContainKey("password");
        assertThat(decoded.getClaims()).doesNotContainKey("passwordHash");
    }
}
