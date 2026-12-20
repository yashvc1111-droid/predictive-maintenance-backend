package com.example.pdm.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** JWT settings from "app.jwt.*". The secret comes from the JWT_SECRET environment variable. */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        String secret,
        @DefaultValue("3600000") long expirationMs) {
}
