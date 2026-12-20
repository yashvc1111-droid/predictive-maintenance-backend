package com.example.pdm.service;

import com.example.pdm.config.AlertProperties;
import com.example.pdm.entity.Severity;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Business rule 1: decides whether a predicted RUL needs an alert and how severe it is.
 * It has no database or Spring dependencies except the config, so it is trivial to unit test.
 *
 * With the default config (threshold 30, bands 10 / 20 / 25):
 *   RUL >= 30      -> no alert
 *   25 <= RUL < 30 -> LOW
 *   20 <= RUL < 25 -> MEDIUM
 *   10 <= RUL < 20 -> HIGH
 *   RUL < 10       -> CRITICAL
 */
@Component
public class AlertRuleEngine {

    private final AlertProperties props;

    public AlertRuleEngine(AlertProperties props) {
        this.props = props;
    }

    public Optional<Severity> evaluate(double predictedRul) {
        if (predictedRul >= props.rulThreshold()) {
            return Optional.empty();
        }
        if (predictedRul < props.criticalBelow()) {
            return Optional.of(Severity.CRITICAL);
        }
        if (predictedRul < props.highBelow()) {
            return Optional.of(Severity.HIGH);
        }
        if (predictedRul < props.mediumBelow()) {
            return Optional.of(Severity.MEDIUM);
        }
        return Optional.of(Severity.LOW);
    }

    public double getThreshold() {
        return props.rulThreshold();
    }
}
