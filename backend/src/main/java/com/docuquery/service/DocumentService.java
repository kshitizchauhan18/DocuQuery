package com.docuquery.service;

import com.docuquery.dto.DocumentDTO.*;
import com.docuquery.entity.Document;
import com.docuquery.entity.User;
import com.docuquery.repository.ChatRepository;
import com.docuquery.repository.DocumentRepository;
import com.docuquery.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Document Service - Handles document upload and management
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {
    
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final ChatRepository chatRepository;
    private final AIServiceClient aiServiceClient;
    
    @Value("${file.upload-dir}")
    private String uploadDir;
    
    /**
     * Upload and process a PDF document
     */
    public UploadResponse uploadDocument(MultipartFile file) throws IOException {
        User user = getCurrentUser();
        
        // Generate unique document ID
        String documentId = UUID.randomUUID().toString();
        
        // Save file locally
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(uploadPath);
        
        String filename = file.getOriginalFilename();
        Path filePath = uploadPath.resolve(documentId + "_" + filename);
        Files.copy(file.getInputStream(), filePath);
        
        // Create document entity
        Document document = Document.builder()
                .documentId(documentId)
                .user(user)
                .filename(filename)
                .filePath(filePath.toString())
                .fileSize(file.getSize())
                .status(Document.ProcessingStatus.PROCESSING)
                .build();
        
        document = documentRepository.save(document);
        
        try {
            // Send to AI service for processing
            AIServiceClient.IngestResponse response = aiServiceClient.ingestDocument(
                    file.getBytes(),
                    documentId,
                    filename
            );
            
            // Update document with processing results
            document.setChunksCount(response.chunks_created());
            document.setStatus(Document.ProcessingStatus.COMPLETED);
            documentRepository.save(document);
            
            return UploadResponse.builder()
                    .id(document.getId())
                    .documentId(documentId)
                    .filename(filename)
                    .chunksCount(response.chunks_created())
                    .message("Document processed successfully")
                    .build();
            
        } catch (Exception e) {
            log.error("Failed to process document", e);
            document.setStatus(Document.ProcessingStatus.FAILED);
            documentRepository.save(document);
            throw new RuntimeException("Failed to process document: " + e.getMessage());
        }
    }
    
    /**
     * Get all documents for current user
     */
    public List<DocumentResponse> getUserDocuments() {
        User user = getCurrentUser();
        return documentRepository.findByUserOrderByUploadDateDesc(user)
                .stream()
                .map(DocumentResponse::fromEntity)
                .collect(Collectors.toList());
    }
    
    /**
     * Get document by ID (with ownership check)
     */
    public Document getDocument(Long documentId) {
        User user = getCurrentUser();
        return documentRepository.findByIdAndUser(documentId, user)
                .orElseThrow(() -> new RuntimeException("Document not found"));
    }
    
    /**
     * Get document by document UUID (with ownership check)
     */
    public Document getDocumentByDocumentId(String documentId) {
        User user = getCurrentUser();
        return documentRepository.findByDocumentIdAndUser(documentId, user)
                .orElseThrow(() -> new RuntimeException("Document not found"));
    }
    
    /**
     * Delete a document
     */
    @Transactional
    public void deleteDocument(Long documentId) {
        Document document = getDocument(documentId);
        
        try {
            // Delete from AI service (ignore errors - document might not exist there)
            aiServiceClient.deleteDocument(document.getDocumentId());
        } catch (Exception e) {
            log.warn("Failed to delete from AI service: {}", e.getMessage());
        }
        
        try {
            // Delete local file
            Files.deleteIfExists(Paths.get(document.getFilePath()));
        } catch (Exception e) {
            log.warn("Failed to delete local file: {}", e.getMessage());
        }
        
        // Delete related chats first (foreign key constraint)
        chatRepository.deleteByDocument(document);
        
        // Delete from database
        documentRepository.delete(document);
    }
    
    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
}
