package com.example.pdm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** Entry point. @ConfigurationPropertiesScan registers the typed config records in the config package. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class PredictiveMaintenanceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PredictiveMaintenanceApplication.class, args);
    }
}
