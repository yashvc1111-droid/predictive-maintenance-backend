package com.example.pdm.service;

import com.example.pdm.config.AlertProperties;
import com.example.pdm.entity.Severity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Business rule 1: RUL below the threshold creates an alert whose severity depends on the RUL band. */
class AlertRuleEngineTest {

    // threshold 30, CRITICAL < 10, HIGH < 20, MEDIUM < 25, otherwise LOW
    private final AlertRuleEngine engine = new AlertRuleEngine(new AlertProperties(30, 10, 20, 25));

    @ParameterizedTest(name = "RUL {0} -> {1}")
    @CsvSource({
            "29.9, LOW",
            "25.0, LOW",
            "24.9, MEDIUM",
            "20.0, MEDIUM",
            "19.9, HIGH",
            "10.0, HIGH",
            "9.9,  CRITICAL",
            "0.0,  CRITICAL"
    })
    void severityDependsOnRulBand(double rul, Severity expected) {
        assertEquals(Optional.of(expected), engine.evaluate(rul));
    }

    @ParameterizedTest(name = "RUL {0} -> no alert")
    @CsvSource({"30.0", "30.1", "125.0"})
    void noAlertAtOrAboveThreshold(double rul) {
        assertTrue(engine.evaluate(rul).isEmpty());
    }

    @Test
    void thresholdIsConfigurable() {
        AlertRuleEngine stricter = new AlertRuleEngine(new AlertProperties(10, 3, 6, 8));
        assertTrue(stricter.evaluate(15).isEmpty());
        assertEquals(Optional.of(Severity.CRITICAL), stricter.evaluate(2));
    }

    @Test
    void onlyHighAndCriticalCreateWorkOrders() {
        assertEquals(false, Severity.LOW.createsWorkOrder());
        assertEquals(false, Severity.MEDIUM.createsWorkOrder());
        assertEquals(true, Severity.HIGH.createsWorkOrder());
        assertEquals(true, Severity.CRITICAL.createsWorkOrder());
    }
}
