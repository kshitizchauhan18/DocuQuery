package com.docuquery.controller;

import com.docuquery.service.AIServiceClient;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Health Controller - System health checks
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HealthController {
    
    private final AIServiceClient aiServiceClient;
    
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        boolean aiServiceHealthy = aiServiceClient.isHealthy();
        
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "backend", "healthy",
                "aiService", aiServiceHealthy ? "healthy" : "unhealthy",
                "timestamp", System.currentTimeMillis()
        ));
    }
}
