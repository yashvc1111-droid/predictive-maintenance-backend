package com.example.pdm.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Settings for the optional Python ML service (phase 2), from "app.ml.*". */
@ConfigurationProperties(prefix = "app.ml")
public record MlProperties(
        @DefaultValue("false") boolean enabled,
        @DefaultValue("http://localhost:8000") String baseUrl,
        @DefaultValue("5000") int timeoutMs) {
}
