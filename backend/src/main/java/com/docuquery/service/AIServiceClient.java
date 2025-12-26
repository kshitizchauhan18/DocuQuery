package com.docuquery.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * AI Service Client - Communicates with Python FastAPI AI Service
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AIServiceClient {
    
    private final WebClient aiServiceWebClient;
    
    /**
     * Send document to AI service for ingestion
     */
    public IngestResponse ingestDocument(byte[] pdfContent, String documentId, String filename) {
        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("file", new ByteArrayResource(pdfContent) {
            @Override
            public String getFilename() {
                return filename;
            }
        }).contentType(MediaType.APPLICATION_PDF);
        builder.part("document_id", documentId);
        
        return aiServiceWebClient.post()
                .uri("/ingest")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(builder.build()))
                .retrieve()
                .bodyToMono(IngestResponse.class)
                .block();
    }
    
    /**
     * Query document using RAG
     */
    public QueryResponse queryDocument(String question, String documentId) {
        return queryDocument(question, documentId, null);
    }
    
    /**
     * Query document using RAG with conversation context for follow-ups
     */
    public QueryResponse queryDocument(String question, String documentId, String conversationContext) {
        Map<String, Object> request = new java.util.HashMap<>();
        request.put("question", question);
        request.put("document_id", documentId);
        if (conversationContext != null && !conversationContext.isEmpty()) {
            request.put("conversation_context", conversationContext);
        }
        
        return aiServiceWebClient.post()
                .uri("/query")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(QueryResponse.class)
                .block();
    }
    
    /**
     * Delete document from vector store
     */
    public void deleteDocument(String documentId) {
        try {
            aiServiceWebClient.delete()
                    .uri("/document/{documentId}", documentId)
                    .retrieve()
                    .bodyToMono(Void.class)
                    .block();
        } catch (Exception e) {
            log.warn("Failed to delete document from AI service (may not exist): {}", e.getMessage());
            // Don't throw - document might not exist in vector store
        }
    }
    
    /**
     * Check AI service health
     */
    public boolean isHealthy() {
        try {
            aiServiceWebClient.get()
                    .uri("/")
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();
            return true;
        } catch (Exception e) {
            log.error("AI Service health check failed", e);
            return false;
        }
    }
    
    // Response DTOs
    public record IngestResponse(
            String document_id,
            int chunks_created,
            String message
    ) {}
    
    public record QueryResponse(
            String answer,
            List<String> sources,
            double confidence
    ) {}
}
