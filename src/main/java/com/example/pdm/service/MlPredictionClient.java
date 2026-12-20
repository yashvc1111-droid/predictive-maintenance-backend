package com.example.pdm.service;

import com.example.pdm.config.MlProperties;
import com.example.pdm.dto.MlPredictionRequest;
import com.example.pdm.dto.MlPredictionResponse;
import com.example.pdm.exception.ExternalServiceException;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/**
 * Phase 2: calls the Python FastAPI service (ml-service/) to get a RUL prediction.
 * Only used when app.ml.enabled=true and a reading arrives without predictedRul.
 */
@Component
public class MlPredictionClient {

    private final MlProperties props;
    private final RestClient restClient;

    public MlPredictionClient(MlProperties props) {
        this.props = props;
        // Short timeouts so a slow ML service cannot hold a database transaction open for long
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.timeoutMs());
        factory.setReadTimeout(props.timeoutMs());
        this.restClient = RestClient.builder()
                .baseUrl(props.baseUrl())
                .requestFactory(factory)
                .build();
    }

    public boolean isEnabled() {
        return props.enabled();
    }

    public MlPredictionResponse predict(Long machineId, Integer cycle, Map<String, Double> sensorValues) {
        try {
            MlPredictionResponse response = restClient.post()
                    .uri("/predict")
                    .body(new MlPredictionRequest(machineId, cycle, sensorValues))
                    .retrieve()
                    .body(MlPredictionResponse.class);
            if (response == null || response.predictedRul() == null) {
                throw new ExternalServiceException("ML service returned no predictedRul", null);
            }
            return response;
        } catch (RestClientException ex) {
            throw new ExternalServiceException("ML service call failed: " + ex.getMessage(), ex);
        }
    }
}
