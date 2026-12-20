package com.example.pdm.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Alert thresholds, bound from "app.alert.*" in application.yml.
 * All "...Below" values are compared with "strictly less than".
 */
@ConfigurationProperties(prefix = "app.alert")
public record AlertProperties(
        @DefaultValue("30") double rulThreshold,
        @DefaultValue("10") double criticalBelow,
        @DefaultValue("20") double highBelow,
        @DefaultValue("25") double mediumBelow) {
}
