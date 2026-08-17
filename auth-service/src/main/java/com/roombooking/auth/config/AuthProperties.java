package com.roombooking.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "auth")
public record AuthProperties(Jwt jwt, BCrypt bcrypt, Kafka kafka) {

    public record Jwt(String privateKeyPath, String publicKeyPath, int expirationHours) {
    }

    public record BCrypt(int strength) {
    }

    public record Kafka(String userEventsTopic) {
    }
}
