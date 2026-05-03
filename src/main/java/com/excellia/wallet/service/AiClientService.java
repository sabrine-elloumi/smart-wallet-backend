package com.excellia.wallet.service;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class AiClientService {

    private final RestTemplate restTemplate;

    @Value("${ai.service.url}")
    private String aiServiceUrl;

    public AiClientService() {
        this.restTemplate = new RestTemplate();
    }

    public CategorizationResult categorize(String description, BigDecimal amount) {
        try {
            Map<String, Object> request = new HashMap<>();
            request.put("description", description);
            request.put("amount", amount);

            @SuppressWarnings("unchecked")
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    aiServiceUrl + "/api/ai/categorize",
                    request,
                    Map.class
            );

            if (response.getBody() != null) {
                Map<String, Object> body = response.getBody();
                String category = (String) body.get("category");
                Object confObj = body.get("confidence");
                double confidence = confObj instanceof Number ? ((Number) confObj).doubleValue() : 0.0;

                log.info("IA a catégorisé '{}' en '{}' (confiance: {})", description, category, confidence);
                return new CategorizationResult(category, confidence, true);
            }

        } catch (RestClientException e) {
            log.warn("Service IA indisponible, utilisation du mode dégradé : {}", e.getMessage());
        } catch (Exception e) {
            log.error("Erreur lors de l'appel au service IA", e);
        }

        return new CategorizationResult("Autre", 0.0, false);
    }

    public boolean isServiceAvailable() {
        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(
                    aiServiceUrl + "/api/ai/health", Map.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getHealth() {
        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(
                    aiServiceUrl + "/api/ai/health", Map.class);
            return response.getBody() != null ? response.getBody() : new HashMap<>();
        } catch (Exception e) {
            log.warn("IA health unavailable: {}", e.getMessage());
            return new HashMap<>();
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getHistory() {
        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(
                    aiServiceUrl + "/api/ai/history", Map.class);
            return response.getBody() != null ? response.getBody() : new HashMap<>();
        } catch (Exception e) {
            log.warn("IA history unavailable: {}", e.getMessage());
            Map<String, Object> empty = new HashMap<>();
            empty.put("history", java.util.Collections.emptyList());
            return empty;
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> triggerRetrain(boolean useCorrections) {
        try {
            Map<String, Object> request = new HashMap<>();
            request.put("useCorrections", useCorrections);
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    aiServiceUrl + "/api/ai/retrain", request, Map.class);
            return response.getBody() != null ? response.getBody() : new HashMap<>();
        } catch (Exception e) {
            log.error("IA retrain failed: {}", e.getMessage());
            Map<String, Object> error = new HashMap<>();
            error.put("status", "error");
            error.put("message", e.getMessage());
            return error;
        }
    }

    @Data
    public static class CategorizationResult {
        private final String category;
        private final double confidence;
        private final boolean aiAvailable;
    }
}
